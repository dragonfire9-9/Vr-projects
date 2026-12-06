using System;
using System.Collections.Generic;
using System.IO;
using System.Runtime.CompilerServices;
using System.Security.Cryptography;
using System.Text;
using System.Threading.Tasks;
using UnityEngine;
using UnityEngine.Networking;

namespace SoulCraft
{
    public class HttpException : Exception
    {
        public readonly long Status;
        public readonly string Body;
        public HttpException(string url, long status, string error, string body)
            : base($"HTTP {status} {error} ({url})")
        { Status = status; Body = body; }
    }

    public static class Net
    {
        public const string UserAgent = "SoulCraftLauncher/0.2 (Quest VR launcher)";

        public static TaskAwaiter<UnityWebRequest> GetAwaiter(this UnityWebRequestAsyncOperation op)
        {
            var tcs = new TaskCompletionSource<UnityWebRequest>();
            if (op.isDone) tcs.SetResult(op.webRequest);
            else op.completed += _ => tcs.TrySetResult(op.webRequest);
            return tcs.Task.GetAwaiter();
        }

        static async Task<string> Send(UnityWebRequest req, Dictionary<string, string> headers)
        {
            using (req)
            {
                req.SetRequestHeader("User-Agent", UserAgent);
                if (headers != null) foreach (var kv in headers) req.SetRequestHeader(kv.Key, kv.Value);
                req.timeout = 30;
                await req.SendWebRequest();
                string body = req.downloadHandler != null ? req.downloadHandler.text : null;
                if (req.result != UnityWebRequest.Result.Success)
                    throw new HttpException(req.url, req.responseCode, req.error, body);
                return body;
            }
        }

        public static Task<string> GetText(string url, Dictionary<string, string> headers = null)
            => Send(UnityWebRequest.Get(url), headers);

        public static async Task<object> GetJson(string url, Dictionary<string, string> headers = null)
            => Json.Parse(await GetText(url, headers));

        public static async Task<object> PostForm(string url, Dictionary<string, string> form)
        {
            var sb = new StringBuilder();
            foreach (var kv in form)
            {
                if (sb.Length > 0) sb.Append('&');
                sb.Append(Uri.EscapeDataString(kv.Key)).Append('=').Append(Uri.EscapeDataString(kv.Value));
            }
            var req = new UnityWebRequest(url, "POST")
            {
                uploadHandler = new UploadHandlerRaw(Encoding.UTF8.GetBytes(sb.ToString())),
                downloadHandler = new DownloadHandlerBuffer()
            };
            req.SetRequestHeader("Content-Type", "application/x-www-form-urlencoded");
            return Json.Parse(await Send(req, null));
        }

        public static async Task<object> PostJson(string url, object payload, Dictionary<string, string> headers = null)
        {
            var req = new UnityWebRequest(url, "POST")
            {
                uploadHandler = new UploadHandlerRaw(Encoding.UTF8.GetBytes(Json.Serialize(payload))),
                downloadHandler = new DownloadHandlerBuffer()
            };
            req.SetRequestHeader("Content-Type", "application/json");
            req.SetRequestHeader("Accept", "application/json");
            return Json.Parse(await Send(req, headers));
        }

        /// <summary>Downloads to disk (via a .part file). Skips the download when the file already matches sha1.</summary>
        public static async Task DownloadFile(string url, string path, string sha1 = null, int attempts = 3)
        {
            if (File.Exists(path) && (string.IsNullOrEmpty(sha1) || Sha1(path) == sha1)) return;
            Directory.CreateDirectory(Path.GetDirectoryName(path));
            string part = path + ".part";
            Exception last = null;
            for (int a = 0; a < attempts; a++)
            {
                using (var req = new UnityWebRequest(url, "GET"))
                {
                    req.downloadHandler = new DownloadHandlerFile(part) { removeFileOnAbort = true };
                    req.SetRequestHeader("User-Agent", UserAgent);
                    req.timeout = 120;
                    await req.SendWebRequest();
                    if (req.result == UnityWebRequest.Result.Success)
                    {
                        if (!string.IsNullOrEmpty(sha1) && Sha1(part) != sha1)
                        {
                            last = new IOException("Checksum mismatch for " + Path.GetFileName(path));
                            continue;
                        }
                        if (File.Exists(path)) File.Delete(path);
                        File.Move(part, path);
                        return;
                    }
                    last = new HttpException(url, req.responseCode, req.error, null);
                }
                await Task.Delay(400 * (a + 1));
            }
            throw last ?? new IOException("Download failed: " + url);
        }

        public static async Task<Texture2D> GetTexture(string url)
        {
            using (var req = UnityWebRequestTexture.GetTexture(url, true))
            {
                req.SetRequestHeader("User-Agent", UserAgent);
                await req.SendWebRequest();
                if (req.result != UnityWebRequest.Result.Success)
                    throw new HttpException(url, req.responseCode, req.error, null);
                var tex = DownloadHandlerTexture.GetContent(req);
                tex.filterMode = FilterMode.Point;
                tex.wrapMode = TextureWrapMode.Clamp;
                return tex;
            }
        }

        public static string Sha1(string path)
        {
            using (var sha = SHA1.Create())
            using (var fs = File.OpenRead(path))
            {
                var hash = sha.ComputeHash(fs);
                var sb = new StringBuilder(40);
                foreach (var b in hash) sb.Append(b.ToString("x2"));
                return sb.ToString();
            }
        }
    }

    /// <summary>Runs async jobs with a concurrency cap (used for thousands of asset downloads).</summary>
    public static class Jobs
    {
        public static async Task ForEach<T>(IList<T> items, int maxConcurrent, Func<T, Task> job, Action<int, int> progress = null)
        {
            int next = 0, done = 0;
            Exception failure = null;
            async Task Worker()
            {
                while (failure == null)
                {
                    int idx = next++;
                    if (idx >= items.Count) return;
                    try { await job(items[idx]); }
                    catch (Exception e) { failure = e; return; }
                    done++;
                    progress?.Invoke(done, items.Count);
                }
            }
            var workers = new List<Task>();
            for (int w = 0; w < Mathf.Min(maxConcurrent, items.Count); w++) workers.Add(Worker());
            await Task.WhenAll(workers);
            if (failure != null) throw failure;
        }
    }
}
