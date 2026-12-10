"""Writes assets/nightmarestorm/lang/en_us.json: every name, line of dialogue, document and subtitle."""
import json, os

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'nightmarestorm', 'lang', 'en_us.json')
L = {}
NS = 'nightmarestorm'


def put(k, v):
    assert k not in L, k
    L[k] = v


# ------------------------------------------------------------------ blocks
BLOCKS = {
    'ashgrave_planks': 'Ashgrave Planks', 'ashgrave_plank_stairs': 'Ashgrave Plank Stairs', 'ashgrave_plank_slab': 'Ashgrave Plank Slab',
    'ashgrave_floorboards': 'Ashgrave Floorboards', 'ashgrave_panel': 'Ashgrave Wainscot', 'ashgrave_wallpaper': 'Damask Wallpaper',
    'ashgrave_wallpaper_torn': 'Torn Damask Wallpaper', 'ashgrave_bookshelf': 'Ashgrave Bookshelf', 'ashgrave_bricks': 'Ashgrave Bricks',
    'ashgrave_brick_stairs': 'Ashgrave Brick Stairs', 'ashgrave_brick_slab': 'Ashgrave Brick Slab', 'ashgrave_tiles': 'Chequered Tiles',
    'cracked_marble': 'Cracked Marble', 'ashgrave_slate': 'Ashgrave Slate', 'grimy_glass': 'Grimy Glass', 'portrait': 'Portrait',
    'candelabra': 'Candelabra', 'ritual_candle': 'Ritual Candle', 'grandfather_clock': 'Grandfather Clock', 'rift_frame': 'Rift Frame',
    'rift_portal': 'The Rift', 'sealed_gate': 'Sealed Gate', 'pale_soil': 'Pale Soil', 'ashen_dirt': 'Ashen Dirt', 'deadwood_log': 'Deadwood Log',
    'deadwood_planks': 'Deadwood Planks', 'gloomcap': 'Gloomcap', 'wraithgrass': 'Wraithgrass', 'drowned_planks': 'Drowned Planks',
    'silt': 'Silt', 'cathedral_stone': 'Cathedral Stone', 'cathedral_bricks': 'Cathedral Bricks', 'cathedral_brick_stairs': 'Cathedral Brick Stairs',
    'cathedral_brick_slab': 'Cathedral Brick Slab', 'carved_cathedral_stone': 'Carved Cathedral Stone', 'cathedral_pillar': 'Cathedral Pillar',
    'crimson_stained_glass': 'Crimson Stained Glass', 'violet_stained_glass': 'Violet Stained Glass', 'crimson_rock': 'Crimson Rock',
    'crimson_crust': 'Crimson Crust', 'veined_crimson_rock': 'Veined Crimson Rock', 'ember_bloom': 'Ember Bloom', 'storm_basalt': 'Storm Basalt',
    'storm_glass': 'Storm Glass', 'storm_spire': 'Storm Spire', 'vigil_lantern': 'Vigil Lantern', 'oath_brazier': 'Oath Brazier',
    'light_anchor': 'Lingering Light',
}
for k, v in BLOCKS.items():
    put(f'block.{NS}.{k}', v)
put(f'block.{NS}.sealed_gate.locked.ashgrave', 'The gate is sealed with the Ashgrave crest. Something signed by the family might open it.')
put(f'block.{NS}.sealed_gate.locked.widow', 'A veil of frozen glass bars the way. It answers only to the Widow\'s key.')
put(f'block.{NS}.sealed_gate.locked.storm', 'Lightning crawls across the seal. It wants the Storm\'s own sigil.')
put(f'block.{NS}.vigil_lantern.bound', 'The lantern flares. If you fall, you will wake here.')

# ------------------------------------------------------------------ items: (name, desc, lore)
ITEMS = {
    'ancient_lantern': ('Ancient Lantern', 'Hold use to raise it. Light keeps the Watchers still and the dark at arm\'s length.',
                        '"The flame was lit in 1871 and has not gone out. I have tried." — E.A.'),
    'ashgrave_key': ('Ashgrave Key', 'Opens the sealed basement of Ashgrave Manor.', 'Warm, as if someone has been holding it a long time.'),
    'ashgrave_signet': ('Ashgrave Signet', 'The family seal. Doors in the manor remember it.', 'The A is pressed so deep it has worn through the gold.'),
    'ashgraves_regret': ('Ashgrave\'s Regret', 'A cursed sword. Strikes hard against things from the Otherworld — and takes a little back from you.',
                         'Edmund carried it through the Rift to bring Eleanor home. He used it on the wrong thing.'),
    'bandage': ('Bandage', 'Use to stop bleeding.', 'Torn from a tablecloth. The embroidery reads "Welcome".'),
    'cassette_tape': ('Cassette Tape', 'Use to play the recording.', 'Theo labelled every tape. Some of these labels are not in his handwriting.'),
    'ceremonial_blade': ('Ceremonial Blade', 'A ritual knife. Quick, light, and blessed against spirits.', 'Used once a year at Ashgrave to cut the bread. Once, to cut something else.'),
    'fragment_of_ash': ('Fragment of Ash', 'Taken from the Hollow King. One third of the Storm\'s sigil.', 'Still warm. It smells of a cathedral after the candles go out.'),
    'fragment_of_grief': ('Fragment of Grief', 'Taken from the Widow. One third of the Storm\'s sigil.', 'If you hold it to your ear you can hear a table being set.'),
    'fragment_of_wrath': ('Fragment of Wrath', 'Found in the Observatory. One third of the Storm\'s sigil.', 'It hums at exactly the pitch of the thunder.'),
    'holy_water': ('Holy Water', 'Drink to cleanse hexes and curses.', 'Drawn from the font of the Hollow Cathedral, before it was hollow.'),
    'laudanum': ('Laudanum', 'Drink to dull pain and steady fractured limbs. Clouds the mind.', 'Eleanor\'s prescription. The bottle is almost empty.'),
    'lumen_bolt': ('Lumen Bolt', 'Ammunition for the Lumen Repeater.', 'A sliver of lantern-light, folded into glass.'),
    'lumen_repeater': ('Lumen Repeater', 'Fires bolts of light. Devastating against Shades and Storm Wraiths.', 'Built in the Observatory by someone who could not sleep.'),
    'manuscript': ('Manuscript', 'Use to read.', ''),
    'penitent_hammer': ('Penitent Hammer', 'A slow, crushing relic. Its blows shatter wards.', 'The Hollow King rang his bell with it. Every toll was a name.'),
    'protective_talisman': ('Protective Talisman', 'Worn in the offhand, it softens the first spectral blow.', 'Iris made it from wire and a button. It works anyway.'),
    'sealed_memory': ('Sealed Memory', 'Use to relive it.', ''),
    'spirit_box': ('Spirit Box', 'Hold to sense nearby spirits. The static grows louder as they draw closer.', 'Theo\'s. He swore it was for the documentary.'),
    'spirit_thread': ('Spirit Thread', 'Crafting material shed by Shades.', 'It ties itself into knots when nobody is looking.'),
    'splint': ('Splint', 'Use to set a fractured limb.', 'Two chair legs and a curtain cord.'),
    'storm_compass': ('Storm Compass', 'Points towards whatever the night wants you to find next.', 'Mara\'s. It pointed at Ashgrave for nine years before she followed it.'),
    'storm_sigil': ('Storm Sigil', 'Grief, ash and wrath, made one. Opens the Eye of the Storm.', 'It is heavier than the three pieces were.'),
    'veil_key': ('Veil Key', 'Opens the way out of the Mirror Manor.', 'Glass, but it does not break. It does not reflect you either.'),
    'wraithbone_spear': ('Wraithbone Spear', 'A throwing spear. Returns to the hunter who picks it up.', 'Carved from something that used to fly.'),
}
for k, (n, d, lore) in ITEMS.items():
    put(f'item.{NS}.{k}', n)
    put(f'item.{NS}.{k}.desc', d)
    put(f'item.{NS}.{k}.lore', lore or 'Some things are only paper until you read them.')
put(f'item.{NS}.lumen_repeater.empty', 'Out of lumen bolts.')
put(f'item.{NS}.medical.unneeded', 'You don\'t need that right now.')
put(f'item.{NS}.spirit_box.found', 'The static spikes. %s presence(s) nearby.')
put(f'item.{NS}.spirit_box.quiet', 'Only static.')
EGGS = {'watcher': 'Watcher', 'hollow_villager': 'Hollow Villager', 'gloam_crawler': 'Gloam Crawler', 'shade': 'Shade',
        'crimson_hound': 'Crimson Hound', 'hollow_squire': 'Hollow Squire', 'storm_wraith': 'Storm Wraith'}
for k, v in EGGS.items():
    put(f'item.{NS}.{k}_spawn_egg', f'{v} Spawn Egg')
put(f'itemGroup.{NS}', 'The Nightmare Before the Storm')
put(f'tooltip.{NS}.shift', 'Hold Shift for lore')

# ------------------------------------------------------------------ entities
ENT = dict(EGGS)
ENT.update({'widow': 'The Widow', 'widow_reflection': 'Reflection of the Widow', 'hollow_king': 'The Hollow King',
            'stormbringer': 'The Stormbringer', 'friend': 'Friend', 'boss_projectile': 'Malice', 'lumen_bolt': 'Lumen Bolt',
            'thrown_spear': 'Wraithbone Spear'})
for k, v in ENT.items():
    put(f'entity.{NS}.{k}', v)

# ------------------------------------------------------------------ effects, damage, injuries
EFFECTS = {'bleeding': 'Bleeding', 'fractured': 'Fractured', 'distorted': 'Distorted', 'hexed': 'Hexed', 'sealed': 'Sealed',
           'static': 'Static', 'terror': 'Terror', 'warded': 'Warded'}
for k, v in EFFECTS.items():
    put(f'effect.{NS}.{k}', v)
DEATH = {
    'bleeding': ('%1$s bled out in the dark', '%1$s bled out while fleeing %2$s'),
    'spectral': ('%1$s was claimed by the Otherworld', '%1$s was claimed by %2$s'),
    'storm': ('%1$s was struck down by the Storm', '%1$s was struck down by %2$s'),
    'storm_wall': ('%1$s walked into the Storm', '%1$s was driven into the Storm by %2$s'),
}
for k, (a, b) in DEATH.items():
    put(f'death.attack.{NS}.{k}', a)
    put(f'death.attack.{NS}.{k}.player', b)
put(f'injury.{NS}.sealed', 'Something seals your hands. You cannot use items.')
for limb, txt in (('right_arm', 'Your right arm goes cold and translucent. It no longer answers you.'),
                  ('left_arm', 'Your left arm drifts away from you in a curl of pale light.'),
                  ('legs', 'Your legs fade to mist. You can barely stand.')):
    put(f'injury.{NS}.severed.{limb}', txt)
HUD = {'bleeding': 'Bleeding', 'fractured': 'Fractured', 'hexed': 'Hexed', 'sealed': 'Sealed', 'static': 'Static',
       'severed_right_arm': 'Right arm severed', 'severed_left_arm': 'Left arm severed', 'severed_legs': 'Legs severed', 'spirit_box': 'Spirit Box'}
for k, v in HUD.items():
    put(f'hud.{NS}.{k}', v)

# ------------------------------------------------------------------ objectives
OBJ = {
    'manor': 'Explore Ashgrave Manor', 'basement': 'Descend into the sealed basement', 'rift': 'Follow your friends through the Rift',
    'mirror_manor': 'Find your friends in the Forgotten Forest', 'descend': 'Descend beneath the Mirror Manor',
    'widow': 'Defeat the Widow', 'village': 'Search the Drowned Village', 'cathedral': 'Enter the Hollow Cathedral',
    'king': 'Defeat the Hollow King', 'observatory': 'Climb the Observatory in the Crimson Expanse', 'eye': 'Enter the Eye of the Storm',
    'storm': 'Defeat the Stormbringer', 'complete': 'Go home',
}
for k, v in OBJ.items():
    put(f'objective.{NS}.{k}', v)
put(f'objective.{NS}.header', 'Objective')
put(f'objective.{NS}.elsewhere', 'elsewhere')

# ------------------------------------------------------------------ story messages
put(f'story.{NS}.boss_waits', '%s is waiting for you.')
put(f'story.{NS}.building', 'The house is remembering itself...')
put(f'story.{NS}.join', 'The storm has been waiting for you.')
put(f'story.{NS}.storm_wall', 'The wind will not let you pass.')
put(f'boss.{NS}.warded', 'Warded')

# ------------------------------------------------------------------ titles
TITLES = {
    'main': ('The Nightmare Before the Storm', 'Ashgrave Manor, 11:47 p.m.'),
    'forest': ('The Forgotten Forest', 'Chapter One'),
    'widow': ('The Widow', 'Eleanor Ashgrave, who set the table'),
    'hollow_king': ('The Hollow King', 'Aurel, who kept his crown'),
    'stormbringer': ('The Stormbringer', 'It remembers everyone'),
    'end': ('After the Storm', 'Thank you for remembering them'),
}
for k, (a, b) in TITLES.items():
    put(f'title.{NS}.{k}', a)
    put(f'title.{NS}.{k}.sub', b)

# ------------------------------------------------------------------ speakers
for k, v in {'mara': 'Mara', 'theo': 'Theo', 'iris': 'Iris', 'entity': '???', 'widow': 'The Widow', 'hollow_king': 'The Hollow King',
             'stormbringer': 'The Stormbringer', 'narrator': '', 'edmund': 'Edmund Ashgrave', 'eleanor': 'Eleanor Ashgrave'}.items():
    put(f'speaker.{NS}.{k}', v)

# ------------------------------------------------------------------ cinematics
CINE = {
    'sanctuary': ['They stopped. Why did they stop?',
                  'It\'s his house. Even they won\'t walk into it uninvited.'],
    'intro': ['Here. This is the place on the map. Ashgrave Manor.',
              'Great. Abandoned mansion, thunderstorm, no phone signal. Recording, by the way. For the documentary.',
              'I know this house. I\'ve never been here... but I\'ve painted that window.',
              'The storm\'s right on top of us. Inside, everyone. Now.',
              'After you. Seriously. After you.'],
    'rift_open': ['The paintings... the fourth face, it\'s clearing.',
                  'Okay, that\'s a hole. In the air. Why is there a hole in the air?',
                  'Welcome home, guests. The table is set.',
                  'Grab my hand— don\'t let go!'],
    'arrival': ['Everyone okay? Sound off. Theo? Iris?',
                'The trees are listening. Can you feel it?',
                'Note for the documentary: we are not in Kansas. We are not anywhere.'],
    'widow_intro': ['Hey. Hey, lady in the veil. Very spooky. Can we talk about this?',
                    'You came back. They always come back. Sit, darling. Your voice will look lovely on my table.',
                    'Guys? I can\'t— I can\'t move my—',
                    'Theo! Light the candles! She can\'t stand the light!'],
    'widow_death': ['Edmund... is that you? Have you come to take me home?',
                    'Theo\'s recorder. It\'s still running.',
                    'He\'s still talking. On the tape. He\'s still talking.'],
    'king_intro': ['He\'s the one from my sketchbook. The one with no face.',
                   'Kneel. Every face in this valley is mine. I traded each of them for one more dawn, and I will trade yours.',
                   'The window. If I finish the picture, the light comes through.'],
    'iris_window': ['I know how it ends now. I painted it a hundred times.',
                    'Iris, come down from there. Please.',
                    'Someone has to hold the light. Go. Find Mara. Don\'t look back.',
                    'It\'s beautiful from up here. You should see the colours.'],
    'storm_intro': ['I dreamed of this place every night for nine years. I thought if I came here, it would stop.',
                    'Mara. You came back. You always bring me something.',
                    'Witness. You will remember all of this. That is what you are for.',
                    'Not this time.'],
    'mara_sacrifice': ['Its heart is open. I can hold it, but not for long.',
                       'Don\'t argue. You\'re the one who gets to remember. So remember us properly.',
                       'Now! Do it now!'],
    'ending': ['Who... will remember... me...',
               'The storm breaks. For the first time in a hundred and fifty years, the Otherworld is quiet.'],
    'epilogue': ['You wake on the lawn of Ashgrave Manor. The grass is wet. The sky is clear.',
                 'Inside, in the hall, the old painting shows three young people laughing, and a fourth face — yours — perfectly clear.',
                 'Far out on the horizon, very small, a storm is gathering. It can wait. You remember them. That is enough.'],
    'memory_first_guests': ['Our first guests, Eleanor. Imagine it. The whole county will talk.',
                            'Edmund, the floor is humming again. Under the cellar. Can\'t you hear it?',
                            'Nonsense, darling. Set another place at the table.'],
    'memory_iris_dream': ['In the dream, there is always a window. Red and violet. A man with no face beneath it.',
                          'And I am always painting. I never get to see the last colour.',
                          'Finish it.'],
}
for script, lines in CINE.items():
    for i, line in enumerate(lines):
        put(f'cine.{NS}.{script}.{i}', line)

# ------------------------------------------------------------------ friends
FRIEND_NAMES = {'mara': 'Mara', 'theo': 'Theo', 'iris': 'Iris'}
TALK = {
    'mara': {
        'manor': ['Stay close. If anyone splits up, I\'ll kill you myself.', 'This map was in my grandmother\'s things. I never showed you how old it is.', 'The front door was unlocked. Who leaves a door unlocked for a hundred years?'],
        'forest': ['Watch the tall ones. Don\'t look away from them. Trust me.', 'We find Theo and Iris and we go home. That\'s the whole plan.', 'The compass still works. It just points somewhere new.'],
        'drowned': ['Don\'t drink the water. Don\'t even look at it.', 'I keep counting us and getting the wrong number.', 'Theo would have a joke for this. I can\'t think of one.'],
        'storm': ['I know this road. I walked it every night in my sleep.', 'If something happens to me, you keep walking.', 'It\'s not your fault. None of it. Remember that part too.'],
    },
    'theo': {
        'manor': ['Day one. Mara\'s map has led us to a haunted house. Shocking twist.', 'I\'m not scared, I\'m narrating.', 'If I scream it\'s for the audience.'],
        'forest': ['The tape keeps picking up a fifth voice. I\'m choosing not to think about it.', 'Is it me or are the trees closer than they were?', 'Hey. Thanks for not leaving me back there.'],
        'drowned': ['...', '...', '...'],
        'storm': ['...', '...', '...'],
    },
    'iris': {
        'manor': ['I painted this hallway. The wallpaper, the clock. All of it.', 'The portraits are watching the stairs. Not us. The stairs.', 'There\'s a fourth face in every painting. I never could finish it.'],
        'forest': ['The colours here are wrong. Like a palette left out in the rain.', 'Theo\'s tapes are still in my bag. I\'ll carry them.', 'I can hear someone singing in a church. There isn\'t a church.'],
        'drowned': ['The King is talking to me. He knows my name.', 'These people traded their faces. I can see the outlines where they used to be.', 'When we get to the cathedral, let me go first.'],
        'storm': ['...', '...', '...'],
    },
}
IDLE = {
    'mara': ['Keep moving.', 'Did you hear that?', 'Check your light.', 'We\'re close. I can feel it.'],
    'theo': ['Battery\'s at forty percent. Fine. Fine.', 'This is going to be an amazing documentary. If we live.', 'Who\'s humming? Is someone humming?', 'Nope. Nope nope nope.'],
    'iris': ['Look at the light on that.', 'I\'ve been here before.', 'Shh. Listen.', 'Don\'t touch the paintings.'],
}
TRIGGERS = {
    'mara': {'lantern': 'Here, take Grandfather\'s lantern. Hold it up if anything moves. Trust me on that.', 'hall': 'The hall. That staircase — I\'ve walked up it in my sleep.', 'wrath': 'The last fragment. Put it with the others before it changes its mind.',
             'sigil': 'That\'s the key to the Eye. I\'m not ready. Let\'s go anyway.', 'eye_gate': 'This is it. Whatever happens past this gate, keep your eyes open.',
             'run': 'They heard us. Don\'t look back. The cathedral. RUN!'},
    'theo': {'study': 'Desk, journals, creepy drawings. Somebody kept notes. Let\'s read the notes.'},
    'iris': {'mirror': 'That\'s Ashgrave. But it\'s backwards. Theo\'s in there — I can hear the tape.',
             'village': 'The bell. They used to ring it for every face he took.',
             'basement': 'The floor down here is humming. Like the house is breathing.'},
}
for fid, name in FRIEND_NAMES.items():
    put(f'friend.{NS}.{fid}', name)
    for group, lines in TALK[fid].items():
        for i, line in enumerate(lines):
            put(f'friend.{NS}.{fid}.talk.{group}.{i}', line)
    for i, line in enumerate(IDLE[fid]):
        put(f'friend.{NS}.{fid}.idle.{i}', line)
    for t, line in TRIGGERS[fid].items():
        put(f'friend.{NS}.{fid}.trigger.{t}', line)

# ------------------------------------------------------------------ horror
WHISPERS = ['Behind you.', 'Set another place.', 'You\'re the one who stays.', 'They\'re already gone. You know that.',
            'Don\'t turn around.', 'Remember us.', 'Count them again.', 'The storm is listening.']
for i, w in enumerate(WHISPERS):
    put(f'horror.{NS}.whisper.{i}', w)
put(f'horror.{NS}.false_friend.mara', 'Over here. Quickly. Don\'t bring the light.')
put(f'horror.{NS}.false_friend.theo', 'Hey! Hey, it\'s me! I got out! Come here!')
put(f'horror.{NS}.false_friend.iris', 'Come and see what I painted. It\'s you.')

# ------------------------------------------------------------------ bosses
BOSS = {
    'widow.dark': 'In the dark, darling, everyone is family.',
    'widow.hint_candle': 'She flinches from the candlelight. Fight her beside a lit candelabra.',
    'widow.phase2': 'So many reflections. Which of us will you set at the table?',
    'widow.phase3': 'Stay. STAY. Everyone always LEAVES.',
    'widow.scream_warn': 'The Widow draws breath to scream...',
    'hollow_king.beam': 'Look upon the light you stole from me.',
    'hollow_king.hint_oath': 'The Oath Braziers feed his ward. Snuff them out.',
    'hollow_king.oath': 'My oath burns as long as my people do.',
    'hollow_king.phase2': 'I gave the Storm my people. I will give it you.',
    'hollow_king.phase3': 'A crown is only a hole you wear on your head.',
    'stormbringer.hint_spire': 'Draw its lightning to the Storm Spires. A charged spire burns through its ward.',
    'stormbringer.invert': 'Left is right. Up is down. Home is here.',
    'stormbringer.phase2': 'I have worn a thousand faces. Shall I wear theirs?',
    'stormbringer.phase3': 'Without me, who will remember them? YOU?',
    'stormbringer.spire_charged': 'The spire crackles with stolen lightning!',
    'stormbringer.mimic_mara': 'It\'s okay. You can stop now. Come and sit with me.',
    'stormbringer.mimic_theo': 'Dude. It\'s me. Put the weapon down, it\'s me.',
    'stormbringer.mimic_iris': 'I finished the painting. Don\'t you want to see?',
}
for k, v in BOSS.items():
    put(f'boss.{NS}.{k}', v)

# ------------------------------------------------------------------ portraits
for k, v in {'guests': 'Four guests at a dinner table. The fourth face is smeared.', 'widow': 'A woman in mourning black. Her veil is wet.',
             'king': 'A king on a throne. Where his face should be, the canvas has been cut away.', 'storm': 'A storm over a field. The clouds form an eye.',
             'edmund': 'Lord Edmund Ashgrave, 1871. He is looking at something behind you.', 'landscape': 'Ashgrave Manor at night. One window is lit.'}.items():
    put(f'painting.{NS}.{k}', v)

# ------------------------------------------------------------------ documents
DOCS = {
    'mara_note': ('A Note in Mara\'s Handwriting', 'Mara Vance', [
        "If you're reading this, you got separated. Don't panic. Head for the hall, the big staircase. Stay where it's light.\n\nI've been here before. I know how that sounds. I'll explain when we're home. — M."]),
    'guest_list': ('Guest List, 1871', 'Eleanor Ashgrave', [
        "Housewarming. Saturday.\n\nThe Reverend and Mrs. Hale\nDr. Pemberton\nMiss Adair\nThe Fairweather brothers\nColonel Lisle and his daughter\n\n(Edmund insists on one more place, unnamed. \"For whoever arrives last,\" he says. He will not explain.)"]),
    'library_ledger': ('Library Ledger', 'Unknown', [
        "Acquired: \"On Thin Places\" (Lisbon, 1702). \"The Book of the Witness\" (no publisher). Seventeen maps of this valley, each drawn by a different hand, each identical, each dated before the house was built.",
        "Note on the maps: every one marks the cellar with the same symbol — a circle with an eye. Edmund has started sleeping in the library."]),
    'ashgrave_history': ('A History of Ashgrave', 'County Historical Society', [
        "Ashgrave Manor was completed in the autumn of 1871 for Lord Edmund Ashgrave, whose fortune came from a cotton mill he sold the year before. Local accounts describe the site as \"unlucky ground\"; the farm that stood there was abandoned twice.",
        "At the housewarming in October 1871, eleven guests, Lady Eleanor Ashgrave and Lord Ashgrave himself vanished in a single night. One guest was found the next morning on the lawn, unharmed, and unable to speak of it.",
        "The house has stood empty since. Surveyors note a persistent low hum from the cellar, and that the clocks, though unwound, keep perfect time."]),
    'edmund_journal_1': ('Edmund\'s Journal, I', 'Edmund Ashgrave', [
        "There is a door under the house that is not a door. When I put my hand to the cellar wall I can feel weather on the other side. Wind. Rain that is not falling here.",
        "Eleanor thinks I am working too hard. She has started setting the table for two extra people. When I ask whom for, she laughs and says I invited them.",
        "I have opened it. Only a crack. There is a forest on the other side, and a light, and a sound like a great many people breathing."]),
    'eleanor_letter': ('A Letter from Eleanor', 'Eleanor Ashgrave', [
        "My dearest sister,\n\nThe house is beautiful and I am so lonely in it. Edmund spends his nights in the cellar. He comes up smelling of rain.",
        "I have decided to give a party. If there are people at the table he will have to sit with us. I will set every place myself. Please come. Please. — Ellie"]),
    'edmund_journal_2': ('Edmund\'s Journal, II', 'Edmund Ashgrave', [
        "Eleanor followed me through. I did not see her go. I found her shawl in the forest, and her voice in the trees, calling the guests to dinner.",
        "There is a king here who has no face. He told me the Storm takes everyone but one. It keeps one, so that someone will remember. That is how it lives.",
        "I am going to bring her home. If I do not come back, burn this house. Burn it and salt the cellar. No — don't. Someone has to remember us."]),
    'eleanor_letter_2': ('A Letter, Unsent', 'Eleanor Ashgrave', [
        "The table is set and nobody comes. I keep their voices in jars so I won't forget how they sounded. Edmund's is the quietest.",
        "If a guest arrives, I will make them stay. Nobody will ever leave the table again."]),
    'guest_list_2': ('Guest List (Revised)', 'Eleanor Ashgrave', [
        "Mara.\nTheo.\nIris.\n\nAnd you, darling. There is always room for you."]),
    'rift_notes': ('Notes on the Rift', 'Edmund Ashgrave', [
        "The frame in the cellar wakes when three keys of the house are near: the signet, the key, and someone who has been dreaming of the place.",
        "It does not take the brave. It takes everyone. Except one."]),
    'village_registry': ('Village Registry', 'Clerk of Low Marrow', [
        "Births, marriages, departures. The last two hundred entries in the registry read the same: \"Given to the King, gladly.\" The handwriting gets worse as it goes on.",
        "The final entry is the clerk's own. \"I have no face to sign with. I sign with the bell.\""]),
    'aurel_decree': ('Decree of King Aurel', 'Aurel, King of the Valley', [
        "By the mercy of the Storm, the sun shall rise again over the valley, and the price of each dawn shall be paid in faces, freely given.",
        "Let the Oath Braziers burn. While they burn my word holds, and while my word holds, I am King."]),
    'cathedral_confession': ('A Confession', 'Unsigned', [
        "I lit the braziers. I knew what they burned. I told myself the King knew best.",
        "If anyone comes, tell them: put out the fires. His ward is our oath. Break the oath."]),
    'iris_sketchbook': ('Iris\'s Sketchbook', 'Iris Lowe', [
        "Sketches: a window with a rose of red and violet glass. A man on a throne with no face. Over and over.",
        "In the margins: \"Who is the fourth person?\" \"Why do I always paint it from above?\"",
        "The last page is a full-colour painting of the cathedral window. One pane is left blank. Under it she has written: \"This one's mine.\""]),
    'observatory_log': ('Observatory Log', 'Unknown', [
        "Night 1. The storm does not move. We do. Everything in this world drifts towards the Eye.",
        "Night 40. The lightning is not random. It seeks the tall iron spires we raised. A spire full of its own lightning burns it. It is afraid of itself.",
        "Night 112. I have built a weapon that fires light. I have hidden the last fragment of the sigil at the top of the tower. I am too tired to climb it again."]),
    'mara_last_note': ('Mara\'s Last Note', 'Mara Vance', [
        "I've dreamed of the Eye since I was twelve. In the dream someone always walks out of it alone. I used to think it was me.\n\nIt isn't. It's you. That's okay. That's what we're for — so that you can tell it right.\n\nTell them Theo was funny. Tell them Iris was brave. Tell them I found the house. — Mara"]),
}
for did, (title, author, pages) in DOCS.items():
    put(f'document.{NS}.{did}.title', title)
    put(f'document.{NS}.{did}.author', author)
    for i, p in enumerate(pages):
        put(f'document.{NS}.{did}.page.{i}', p)
put(f'document.{NS}.credits.title', 'Credits')

# ------------------------------------------------------------------ tapes
TAPES = {
    'theo_tape_1': ('Theo\'s Tape #1', '"DOCUMENTARY — DO NOT RECORD OVER"', [
        "Okay. Okay okay okay. It's Theo. If you find this, I'm— I'm somewhere in the walls. There's a table. It's really long.",
        "She keeps asking me to talk. She likes my voice. So I'm talking. I'm really, really good at talking.",
        "Mara, if you hear this: your map was right. I'm sorry I made fun of it. Iris, the drawings are real, all of them.",
        "Louder, darling.",
        "Hey, Witness. Whoever you are. Light the candles. She hates the light. Do that for me, okay?"]),
    'theo_tape_2': ('Theo\'s Tape #2', '"b-roll (village?)"', [
        "Recording from... I don't know where. It's wet. There's a bell. I think the tape is recording things I haven't said yet.",
        "Theo, is that you? Where are you?",
        "Iris? Iris, don't go to the cathedral. Iris, he's going to ask you to finish it. Don't—",
        "...she can't hear me. Nobody can hear me. Just the tape."]),
    'theo_tape_3': ('Theo\'s Tape #3', '"FINAL CUT"', [
        "Last one. I can feel the Storm getting closer to the tape. It wants the ending.",
        "Mara's going to do something stupid and brave. She always does. Let her. It's her choice.",
        "Give it to me.",
        "No. This one's for the Witness. You walk out. You tell it right. And you make it funny, okay? That's the only note I have."]),
}
for tid, (title, label, lines) in TAPES.items():
    put(f'tape.{NS}.{tid}.title', title)
    put(f'tape.{NS}.{tid}.label', label)
    for i, line in enumerate(lines):
        put(f'tape.{NS}.{tid}.line.{i}', line)

# ------------------------------------------------------------------ memories
put(f'memory.{NS}.memory_first_guests.title', 'Sealed Memory: The First Guests')
put(f'memory.{NS}.memory_iris_dream.title', 'Sealed Memory: Iris\'s Dream')

# ------------------------------------------------------------------ credits (24 lines, '#' = heading)
CREDITS = ['#THE NIGHTMARE BEFORE THE STORM', '', 'A story of Ashgrave Manor', '', '#In memory of', 'Mara Vance — who found the house',
           'Theo Hart — who kept talking', 'Iris Lowe — who held the light', '', '#And of', 'Edmund and Eleanor Ashgrave',
           'Aurel, last King of the Valley', 'The people of Low Marrow', '', '#Design, code, art and sound', 'Generated and assembled for this mod',
           '', '#Witness', 'You', '', 'The storm is still out there.', 'It can wait.', '', 'Thank you for playing.']
assert len(CREDITS) == 24
put(f'credits.{NS}.title', 'After the Storm')
for i, c in enumerate(CREDITS):
    put(f'credits.{NS}.line.{i}', c)

# ------------------------------------------------------------------ subtitles
SUB = {
    'ambient.wind': 'Wind howls', 'ambient.wind_gust': 'A gust of wind', 'ambient.mansion': 'The house settles', 'ambient.creak': 'Something creaks',
    'ambient.forest': 'The forest stirs', 'ambient.whisper': 'Whispering', 'ambient.drip': 'Water drips', 'ambient.water': 'Water laps',
    'ambient.choir': 'A distant choir', 'ambient.rumble': 'The ground rumbles', 'ambient.storm': 'The storm rages', 'ambient.thunder': 'Thunder',
    'ambient.footsteps': 'Footsteps', 'ambient.heartbeat': 'Your heartbeat', 'ambient.clock': 'A clock ticks', 'ambient.music_box': 'A music box plays',
    'ambient.hum': 'A low hum', 'event.door_creak': 'A door creaks open', 'event.knock': 'Knocking', 'event.sting': 'Something is wrong',
    'event.silence_ring': 'Ringing silence', 'event.whisper_close': 'Someone whispers in your ear', 'event.distort': 'Reality warps',
    'entity.watcher.breath': 'Watcher breathes', 'entity.watcher.vanish': 'Watcher vanishes', 'entity.hollow.groan': 'Hollow groans',
    'entity.hollow.hurt': 'Hollow hurts', 'entity.hollow.death': 'Hollow dies', 'entity.crawler.click': 'Crawler clicks', 'entity.crawler.screech': 'Crawler screeches',
    'entity.shade.wail': 'Shade wails', 'entity.hound.growl': 'Hound growls', 'entity.hound.bark': 'Hound barks', 'entity.squire.clank': 'Armour clanks',
    'entity.wraith.howl': 'Storm Wraith howls', 'entity.creature.death': 'Creature dies', 'entity.widow.laugh': 'The Widow laughs',
    'entity.widow.scream': 'The Widow screams', 'entity.widow.hurt': 'The Widow hurts', 'entity.king.roar': 'The Hollow King roars',
    'entity.king.slam': 'A crushing blow', 'entity.king.bell': 'A great bell tolls', 'entity.king.hurt': 'The Hollow King hurts',
    'entity.storm.roar': 'The Stormbringer roars', 'entity.storm.crack': 'Lightning cracks', 'entity.storm.hurt': 'The Stormbringer hurts',
    'entity.boss.death': 'A nightmare ends', 'item.lantern.swing': 'Lantern swings', 'item.compass.tick': 'Compass ticks',
    'item.spirit_box.static': 'Spirit box crackles', 'item.bandage': 'Bandage wrapped', 'item.drink': 'Drinking', 'item.blade.swing': 'Blade swings',
    'item.hammer.slam': 'Hammer slams', 'item.repeater.fire': 'Repeater fires', 'item.tape.play': 'Tape plays', 'item.page_turn': 'Page turns',
    'item.relic.pulse': 'Relic pulses', 'block.portal.hum': 'The Rift hums', 'block.portal.open': 'The Rift opens', 'block.gate.unseal': 'A seal breaks',
    'block.candle.ignite': 'Candle lit', 'block.floor.creak': 'Floorboards creak', 'injury.bleed': 'Bleeding', 'injury.fracture': 'Bone cracks',
    'injury.sever': 'Spectral severance', 'injury.heal': 'Wound closes', 'voice.mara': 'Mara speaks', 'voice.theo': 'Theo speaks',
    'voice.iris': 'Iris speaks', 'voice.entity': 'Something speaks',
    'ui.glitch': 'The screen glitches', 'ui.hover': 'Static crackles', 'ui.click': 'A hollow click', 'ui.paper_tear': 'Paper tears',
    'ui.paper_rustle': 'Paper rustles', 'ui.glass_crack': 'Glass cracks', 'ui.glass_shatter': 'Glass shatters', 'ui.final_toll': 'A final toll',
    'life.lost': 'A life slips away', 'life.game_over': 'The storm takes you', 'entity.mimic.voice': 'A familiar voice calls',
    **{f'entity.mimic.call.{i}': 'A familiar voice calls' for i in range(6)},
    **{f'entity.mimic.breath.{i}': 'A familiar voice breathes' for i in range(6)},
    'entity.mimic.reveal': 'Something wrong unfolds', 'entity.mimic.consume': 'Something is taken', 'entity.mimic.step': 'Footsteps that are almost right',
}
for k, v in SUB.items():
    put(f'subtitles.{NS}.{k}', v)

# ------------------------------------------------------------------ config screen
for k, v in {'graphics': 'Graphics', 'quality': 'Atmosphere Quality', 'particleDensity': 'Particle Density', 'particleBudget': 'Particle Budget',
             'postEffects': 'Post-Processing', 'bloom': 'Bloom', 'chromaticAberration': 'Chromatic Aberration', 'filmGrain': 'Film Grain',
             'fogDistance': 'Fog Distance', 'customSky': 'Custom Sky', 'camera': 'Camera', 'cameraShake': 'Camera Shake', 'headBob': 'Breathing Motion',
             'cinematicLetterbox': 'Cinematic Letterbox', 'accessibility': 'Accessibility', 'reduceFlashing': 'Reduce Flashing', 'subtitles': 'Subtitles',
             'subtitleScale': 'Subtitle Scale', 'textSpeed': 'Text Speed', 'disableControlInversion': 'Disable Control Inversion', 'audio': 'Audio',
             'musicVolume': 'Music Volume', 'ambienceVolume': 'Ambience Volume', 'interface': 'Interface', 'customTitleScreen': 'Custom Title Screen'}.items():
    put(f'{NS}.configuration.{k}', v)
put(f'{NS}.configuration.title', 'The Nightmare Before the Storm')
for k, v in {'glitchMultiplayerButton': 'Hidden Multiplayer Entry', 'viewModelMotion': 'View-Model Motion', 'multiplayer': 'Multiplayer',
             'lobbyService': 'Lobby Service Address', 'proximityVoice': 'Proximity Voice Chat', 'pushToTalk': 'Push to Talk',
             'voiceVolume': 'Voice Volume', 'voiceRange': 'Voice Range', 'mimicry': 'Mimicry (Privacy)',
             'allowSyntheticVoiceImitation': 'Allow Synthetic Voice Imitation', 'syntheticVoicePitch': 'Synthetic Voice Pitch',
             'syntheticVoiceTimbre': 'Synthetic Voice Breathiness', 'lighting': 'Lighting', 'dynamicLights': 'Dynamic Hand Lights',
             'dynamicLightInterval': 'Dynamic Light Update Interval', 'mimics': 'Mimics', 'lifetimeSeconds': 'Lifetime (seconds)',
             'voiceActivationThreshold': 'Voice Activation Threshold (dB)', 'microphoneGain': 'Microphone Gain',
             'voice': 'Voice Chat', 'lightGrading': 'Light Mood & Lightning', 'maxRange': 'Maximum Voice Range',
             'appearanceRate': 'Appearance Rate', 'tellStrength': 'Tell Strength', 'syntheticVoices': 'Allow Synthetic Voice Imitation'}.items():
    put(f'{NS}.configuration.{k}', v)

put('key.categories.nightmarestorm', 'The Nightmare Before the Storm')
put('key.nightmarestorm.push_to_talk', 'Push to Talk')
put('voice.nightmarestorm.you', 'Talking')
put('voice.nightmarestorm.no_mic', 'No microphone found')

# ------------------------------------------------------------------ multiplayer lobby
LOBBY = {
    'button': 'MULTIPLAYER', 'button.narration': 'Multiplayer lobbies', 'title': 'OTHERS IN THE STORM',
    'subtitle.browse': 'Find someone to share the dark with.', 'subtitle.host': 'Open your nightmare to others.',
    'subtitle.pick_world': 'Choose the world they will wake in.', 'subtitle.lobby': 'Stay together. Count heads often.',
    'join': 'Join', 'host': 'Host a Lobby', 'refresh': 'Refresh', 'code': 'Lobby code', 'join_code': 'Join by code',
    'or_host': 'Or open your own', 'invitations': 'Invitations', 'no_invites': 'Nobody has called for you.',
    'invite_from': '%s calls you', 'accept': '[Answer]', 'dismiss': '[Ignore]', 'public_lobbies': 'Open lobbies',
    'no_lobbies': 'No one else is out there. Yet.', 'row': '%s · %s', 'host_lost_short': 'host lost',
    'lobby_name': 'Name', 'visibility': 'Visibility', 'entry': 'Entry', 'size': 'Players',
    'vis.public': 'Public: listed', 'vis.private': 'Private: code only',
    'invite_only.on': 'Invitation only', 'invite_only.off': 'Anyone with the code', 'max': 'Up to %s players',
    'host_this': 'Host This World', 'pick_world': 'Choose a World…', 'new_world': 'New World…',
    'host_need_sp': 'Only a single-player world can be hosted.',
    'host_note': 'Your world runs on your computer; the lobby service only introduces players\nand relays their connection to you. Nothing to port-forward.',
    'no_worlds': 'No worlds yet. Create one.', 'registering': 'Calling into the storm…', 'joining': 'Reaching for them…',
    'world_failed': 'That world could not be opened.', 'code_length': 'Codes are six characters.',
    'loading': 'Listening', 'service': 'Lobby service: %s',
    'roster': 'Gathered (%s/%s)', 'role.host': 'Host', 'role.cohost': 'Co-host', 'role.member': 'Member',
    'state.connected': 'in the world', 'state.away': 'lost contact', 'state.joining': 'on their way',
    'promote': '[Co-host]', 'demote': '[Member]', 'kick': '[Remove]', 'invite_friend': 'Invite by name',
    'invite_name': 'Player name', 'invite_hint': 'player', 'invite': 'Call', 'invited': 'You called out to %s.',
    'copy_code': 'Copy Code', 'copied': 'Code copied.', 'close': 'Close Lobby', 'leave': 'Leave Lobby', 'rejoin': 'Rejoin World',
    'locked': 'Locked: no new players', 'unlocked': 'Open to new players', 'hosted_by': 'Hosted by %s',
    'host_lost': 'The host has gone quiet… waiting', 'relay_up': 'Others can reach your world', 'relay_wait': 'Reaching the relay…',
    'chapter': 'Chapter: %s', 'title_screen': 'Title Screen', 'pause.open': 'Open to Lobby', 'pause.lobby': 'Lobby…',
    'hosting': 'Lobby %s is open. Others can now join your world.', 'kicked': 'The host removed you from the lobby.',
    'not_member': 'You are not part of this lobby. Join it from the lobby screen first.',
}
for k, v in LOBBY.items():
    put(f'lobby.{NS}.{k}', v)

# ------------------------------------------------------------------ lives
for k, v in {'rise': 'Rise Again', 'watch': 'Watch the Others', 'lost': 'A CANDLE GOES OUT', 'last': 'THE LAST FLAME',
             'remain': '%s lives remain', 'remain_one': 'One life remains', 'game_over': 'GAME OVER',
             'restart': 'Begin Again', 'spectate': 'Watch the Dark', 'rewinding': 'The night winds back…',
             'over_host': 'Every flame is out. You can begin the night again.',
             'over_wait': 'Every flame is out. Waiting for the host to begin again.'}.items():
    put(f'life.{NS}.{k}', v)
put(f'entity.{NS}.mimic', 'Mimic')
for i, v in enumerate(['Over here…', 'Wait for me!', 'I found something. Come look.', 'Help me… please.', 'This way. Quickly.', 'Where did everyone go?']):
    put(f'mimic.{NS}.call.{i}', v)
put(f'mimic.{NS}.beckon', 'beckons you over, without a word')
put(f'speaker.{NS}.player', 'Someone')
put(f'completion.{NS}.title', 'CAMPAIGN COMPLETED')
put(f'completion.{NS}.subtitle', 'The storm has passed. Something of it stays with you.')
put(f'story.{NS}.rewind', 'The storm forgets you were ever here. It begins again.')

os.makedirs(os.path.dirname(OUT), exist_ok=True)
json.dump(L, open(OUT, 'w'), indent=1, ensure_ascii=False)
print('lang ok', len(L))
