using System.Threading.Tasks;

namespace SoulCraft
{
    /// <summary>
    /// The part that actually runs Java Edition on the headset: a JVM for Android,
    /// an OpenGL translation layer and a VR mod for each game version. It plugs in here.
    /// Until one is bundled, the launcher installs everything and then reports that clearly.
    /// </summary>
    public interface IGameRuntime
    {
        string Name { get; }
        bool IsAvailable { get; }
        Task Launch(LaunchSpec spec);
    }

    public class MissingRuntime : IGameRuntime
    {
        public string Name => "None";
        public bool IsAvailable => false;
        public Task Launch(LaunchSpec spec) => Task.CompletedTask;
    }

    public static class GameRuntime
    {
        public static IGameRuntime Current = new MissingRuntime();
    }
}
