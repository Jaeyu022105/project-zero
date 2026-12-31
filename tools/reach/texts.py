"""Every word of the hidden realms (DESIGN-DOCUMENT §16h), put at the end of en_us.json. Run from the repo root: python tools/reach/texts.py"""
from __future__ import annotations

import json
from pathlib import Path

LANG = Path("src/main/resources/assets/projectzero/lang/en_us.json")
T: dict[str, str] = {}


def many(prefix, pairs, suffix=""):
    for k, v in pairs.items():
        T[prefix + k + suffix] = v


many("block.projectzero.", {
    "vigil_marble": "Vigil Marble", "vigil_bricks": "Vigil Bricks", "vigil_tiles": "Gilded Vigil Tiles", "vigil_pillar": "Vigil Pillar", "vigil_stairs": "Vigil Brick Stairs", "vigil_slab": "Vigil Brick Slab",
    "cloudturf": "Cloudturf", "cloudstone": "Cloudstone", "gilded_cloudstone": "Gold-Veined Cloudstone", "cloudbank": "Packed Cloud", "haloleaf": "Haloleaf", "halo_lamp": "Halo Lamp", "lightfall": "Lightfall",
    "cinder_rock": "Cinder Rock", "cinder_bricks": "Cinder Bricks", "cinder_tiles": "Cinder Tiles", "cinder_pillar": "Ironbound Cinder Pillar", "cinder_stairs": "Cinder Brick Stairs", "cinder_slab": "Cinder Brick Slab",
    "ashen_soil": "Ashen Soil", "ember_vein": "Ember Vein", "soot_lantern": "Soot Lantern", "updraft": "Burning Updraft", "vigil_gate": "Gate of the Vigil", "cinder_gate": "Gate of Cinders",
    "cockpit_door": "Cockpit Door", "flight_yoke": "Flight Controls", "cabin_hatch": "Cabin Hatch"})
many("item.projectzero.", {
    "cockpit_key": "Cockpit Key", "pale_feather": "Pale Feather", "warm_ash": "Warm Ash", "vigil_feather": "Vigil Feather", "cinder_link": "Cinder Link", "keepers_halo": "Keeper's Halo", "keepers_ember": "Keeper's Ember",
    "ashwater_flask": "Ashwater Flask", "skyward_feather": "Skyward Feather", "downward_ember": "Downward Ember", "seventh_hour": "The Seventh Hour", "dawnmeasure": "Dawnmeasure", "grudgehook": "Grudgehook",
    "twelfth_hand": "The Twelfth Hand", "halcyar_circlet": "Halcyar Circlet", "cindral_shackle": "Cindral Shackle"})
many("item.projectzero.", {
    "cockpit_key": "A flat steel key on a red ribbon. REMOVE BEFORE FLIGHT.",
    "pale_feather": "As long as an arm. It weighs nothing, and it always comes to rest pointing up.",
    "warm_ash": "It was swept up weeks ago. It has not gone cold."}, ".told")
many("tooltip.projectzero.source.", {"upper_reach": "From the watchers above the clouds", "under_reach": "From the hunters under the sea floor", "upper_keeper": "From the keepers of the tower that climbs", "under_keeper": "From the keepers of the tower that sinks"})
many("tooltip.projectzero.reach.", {
    "ashwater": "Drink it to cool down at once.", "token": "Hold it up until it takes you to %s, or home from there.",
    "seventh_hour": "The chain of the one who counted. Its last link is a hand of his clock.", "dawnmeasure": "The Halcyar measure everything twice and strike once.", "grudgehook": "Every link is someone the Cindral have not forgiven."})
ENT = {"plumb_warden": "Plumb Warden", "vigil_lion": "Vigil Lion", "watchwheel": "Watchwheel", "ashlistener": "Ashlistener", "chainhaul": "Chainhaul", "cinderwing": "Cinderwing",
       "dawnhart": "The Dawnhart", "stillwader": "The Stillwader", "stormwright": "The Stormwright", "cairnback": "Old Cairnback", "slagwarden": "The Slagwarden", "gloamgullet": "The Gloamgullet",
       "veilkeeper": "The Bound Veilkeeper"}
many("entity.projectzero.", {**ENT, "reach_folk": "Traveller", "hour_blade": "Sword of the Hours"})
many("item.projectzero.", {k: v + " Spawn Egg" for k, v in ENT.items()}, "_spawn_egg")
many("realm.projectzero.", {"upper_reach": "the Upper Reach", "under_reach": "the Under Reach"})
many("floor.projectzero.upper_reach.", {"1": "First floor: the Dawn Orchard", "2": "Second floor: the Bell Shallows", "3": "Third floor: the Storm Stair", "4": "The Hall of Hours"})
many("floor.projectzero.under_reach.", {"1": "First floor: the Ash Barrows", "2": "Second floor: the Chain Foundry", "3": "Third floor: the Drowned Dark", "4": "The Black Hall"})
many("biome.projectzero.", {"upper_reach": "Upper Reach", "under_reach": "Under Reach", "dawn_orchard": "Dawn Orchard", "bell_shallows": "Bell Shallows", "storm_stair": "Storm Stair", "hall_of_hours": "Hall of Hours",
                             "ash_barrows": "Ash Barrows", "chain_foundry": "Chain Foundry", "drowned_dark": "Drowned Dark", "black_hall": "Black Hall"})

# ---- the plane
many("message.projectzero.plane.", {
    "door": "Locked. The keyhole is small and flat.", "door_open": "The cockpit door is open.", "hands_off": "\"Hands off, please. Back to your seat.\"", "controls": "Height %s. Pull back to climb, push to sink.",
    "hatch.1": "The handle moves a finger's width. Something hisses.", "hatch.2": "The seal gives way. The whole door is shaking."})
many("notice.projectzero.plane.", {
    "hatch": "Cabin door open in flight. This height has no floor.", "stage.1": "This aircraft is above its ceiling.", "stage.2": "The windows are cracking. The hull is not made for this.",
    "stage.3": "Structural failure. There is no air left to fly on.", "stage.4": "Contact with something that is not sky."})

# ---- the realms
many("notice.projectzero.reach.", {
    "arrive.upper_reach": "Unlisted place entered: the Upper Reach. Nobody comes here by accident twice.", "arrive.upper_reach.again": "The Upper Reach.",
    "arrive.under_reach": "Unlisted place entered: the Under Reach. You stopped falling. That is all that can be said for it.", "arrive.under_reach.again": "The Under Reach.",
    "home.upper_reach": "You have left the Upper Reach.", "home.under_reach": "You have left the Under Reach.",
    "floor_done": "Floor %2$s of the tower of %1$s is yours.", "tower_done": "The tower of %1$s is conquered.", "both_done": "Both towers are conquered: the one that climbs and the one that sinks.",
    "pact.upper_reach": "The Halcyar hold you as their own. You stand firmer and carry more life.", "pact.under_reach": "The Cindral have put your name on a link. You hit harder, and the heat below leaves you alone."})
many("message.projectzero.reach.", {
    "mirror": "What you do behind their back comes back to you.", "flee": "You turned your back on a judgment.", "caught": "Something caught you and put you back.", "cooled": "The heat goes out of you.", "heat": "Heat %s",
    "token_no": "Nothing answers it here.", "shut": "The gate stays dark. The keeper of this floor still stands.", "hunt": "Errand: %s of %s"})
many("message.projectzero.veilkeeper.quarter_", {"2": "\"The sixth hour. You are still here.\"", "3": "\"The ninth hour. I have stood long enough.\"", "4": "\"The twelfth hour. Let it all fall.\""})
many("weaver.projectzero.reach.", {
    "1": "So. You cut down the one I chained.", "2": "He was the only judge who ever read your world's sentence aloud, and wept.", "3": "I did not lie to you, little thread. I let you believe I was only the voice of a system.",
    "4": "Go and look down, too. Then come and ask me what I am."})

# ---- the peoples
T["faction.projectzero.upper_reach_angels"] = "the Halcyar"
T["faction.projectzero.upper_reach_angels.desc"] = "The winged people of the Upper Reach, who weigh everything. What they gain in you, the Cindral lose."
T["faction.projectzero.under_reach_devils"] = "the Cindral"
T["faction.projectzero.under_reach_devils.desc"] = "The horned people of the Under Reach, who forget nothing. What they gain in you, the Halcyar lose."
many("standing.projectzero.unlock.upper_reach_angels.", {
    "wary": "Next (Wary): the Halcyar will speak with you.", "neutral": "Next (Neutral): their market and their errands.", "friendly": "Next (Friendly): -5% prices and the Skyward Feather.",
    "honored": "Next (Honored): -10% prices and the Halcyar Circlet.", "revered": "Next (Revered): -15% prices and enchanted golden apples.", "exalted": "Next (Exalted): Dawnmeasure and the blessing of the elder."})
many("standing.projectzero.unlock.under_reach_devils.", {
    "wary": "Next (Wary): the Cindral will speak with you.", "neutral": "Next (Neutral): their market and their errands.", "friendly": "Next (Friendly): -5% prices and the Downward Ember.",
    "honored": "Next (Honored): -10% prices and the Cindral Shackle.", "revered": "Next (Revered): -15% prices and netherite scrap.", "exalted": "Next (Exalted): Grudgehook and the pact of the elder."})
many("folk.projectzero.", {
    "retired_pilot": "Osric Vane", "mechanic": "Bettany Rusk", "cleaner": "Mirela", "traveller": "Tobin Ashcombe", "captain": "Captain Hollis Arden", "first_officer": "First Officer Yune",
    "angel_elder": "Ysmeriel", "angel_trader": "Calantha", "angel_keeper": "Orimund", "devil_elder": "Varrokh", "devil_trader": "Szelle", "devil_keeper": "Drumond"})
for i, n in enumerate(["Ilvane", "Sorrel", "Aurelin", "Theomar", "Liriel", "Caspian", "Oriane", "Halvard", "Seraphe", "Evander"]):
    T[f"folk.projectzero.angel.{i}"] = n
for i, n in enumerate(["Grizha", "Molk", "Ashra", "Torvek", "Neshka", "Brulgar", "Izmene", "Kordh", "Rathe", "Vesska"]):
    T[f"folk.projectzero.devil.{i}"] = n
many("folk.projectzero.title.", {
    "retired_pilot": "Retired pilot", "mechanic": "Aircraft mechanic", "cleaner": "Cabin cleaner", "traveller": "Waiting traveller", "captain": "Captain", "first_officer": "First officer",
    "angel_elder": "Elder of the Halcyar", "angel_trader": "Halcyar trader", "angel_keeper": "Warden of the tower gate", "angel": "Halcyar", "devil_elder": "Elder of the Cindral", "devil_trader": "Cindral trader",
    "devil_keeper": "Warden of the tower pit", "devil": "Cindral"})

D = {
    "retired_pilot.first": "Forty years I flew that thing out there. Now I come to watch it leave. Sit, if you like.", "retired_pilot.again": "Still here. She was four minutes late today.",
    "pilot_years": "Forty years, one kind of plane. You learn every sound she makes. You learn what she can do, too, and what they tell you never to try.",
    "pilot_light": "You have flown, so you know how quiet it gets. Once, at the very top of a climb, I saw a light above the clouds. Not the sun. The sun was behind us. I eased her down again. I have thought about it every day since.",
    "pilot_captain": "Hollis has the seat now. Hollis was my first officer that day, and saw it too. Say you know about the light. Nobody else would think to.",
    "mechanic.first": "Mind the tools. If it's about a delay, it isn't my fault.", "mechanic.again": "You again. She's fuelled, she's fine.",
    "mechanic_plane": "She's rated for the clouds and a bit. Above that the panes go first, then the wing tips. That's not a guess, I've seen the drawings.",
    "mechanic_door": "Cockpit door's a good lock. Only the crew has a key. And whoever fits the locks, of course.",
    "mechanic_key": "Osric's light and Mirela's feather, on the same line. I've found that ash in the wheel bays, still warm. I want to know what it is, and I'm not the one who flies. Here. You didn't get this from me.",
    "mechanic_key_has": "You have one. Don't wave it about.", "mechanic_key_again": "Lost it? They cost me something, so this one costs you 300. Careful, now.", "mechanic_key_poor": "Lost it? A new one is 300 Marks. Come back when you have them.",
    "cleaner.first": "Careful, the floor is wet.", "cleaner.again": "It's always wet when you come.",
    "cleaner_work": "I do the seats, then the galley, then the hold. People lose the strangest things. Teeth, once.",
    "cleaner_hold": "You fly, so tell me. Which bird fits in a luggage hold and leaves a feather as long as my arm? And there was ash under it, warm, weeks after. Take both. I don't like having them.",
    "cleaner_hold_again": "No, no more feathers. I would tell you. I sweep that corner last now.",
    "cleaner_handle": "The front door? The handle is stiff. You have to pull it three times in a row on the ground. In the air nobody would, would they?",
    "traveller.first": "Is that one landing? No. No, it's only yours.", "traveller.again": "Not yet. It will come.",
    "traveller_wait": "I'm waiting for someone. Flight before mine, same day, same route. I landed. They tell me I must have the date wrong.",
    "traveller_flight": "Feathers? Then listen. That plane never landed. A man in row two had been staring at the door. My sister wrote me: he pulled it open over the clouds and stepped out, and there was no fear in his face. And no body, ever. They found his hat. It was scorched.",
    "captain.first": "Passengers stay in the cabin.", "captain.again": "The cabin, please.", "first_officer.first": "You can't be in here.", "first_officer.again": "You really can't be in here.",
    "captain_light": "Who told you about that? Osric. It was Osric. I have flown under it for eleven years and never once looked up. Take the seat. I don't want to know how it ends, and I don't want to have stopped you.",
    "captain_force": "All right. All right! We're out of the seats. You have no idea what you are doing.", "captain_unmoved": "No. Sit down before you fall down. You are not strong enough to frighten me at this height.",
    # above
    "angel_elder.first": "You came through the ceiling of your own world, and you came standing. I am Ysmeriel. We weigh whoever arrives. You are not weighed yet.", "angel_elder.again": "The scale remembers you.",
    "angel_trader.first": "Marks? How charming. Yes, we take them. We like the little crowns on them.", "angel_trader.again": "Look, touch nothing, pay for what you touched.",
    "angel_keeper.first": "The tower stands north of here. It is open to anyone. That is not a kindness.", "angel_keeper.again": "Still whole. Good.",
    "upper_reach.chat.0": "Fight whoever faces you. What you strike from behind, here, strikes you.", "upper_reach.chat.1": "Do not run from the wardens. They dislike it, and their chains are longer than your legs.",
    "upper_reach.chat.2": "A lightfall carries you up if you let it. Lean into it and rise.", "upper_reach.chat.3": "We hear them at night, under everything. The Cindral. They hammer.",
    "upper_reach.chat.4": "Your moon is below us. It is odd to look down on it.", "upper_reach.chat.5": "The Hall of Hours used to be a court. Then somebody chained the judge.",
    "upper_reach.hostile": "You were weighed. Go.", "upper_reach_people": "We are the Halcyar. We were set here to watch a door. The door has been gone a long time. We are still good at watching.",
    "upper_reach_others": "The Cindral say we looked away once. They are right. We do not discuss it with them, and those who love them do not discuss anything with us.",
    "upper_reach.hunt": "The wardens no longer know whom they guard. Put %s of them to rest, face to face.", "upper_reach.goods": "Their feathers should not lie about in the grass. Bring me %s of these: %s.",
    "upper_reach.hunt_more": "%s more. Face to face, remember.", "upper_reach.goods_more": "%s are still missing.", "upper_reach.thanks": "It balances. Take this, and our regard with it.",
    "upper_reach.pact": "You are weighed, and you are ours, if you want to be. The Cindral will hear of it before you have finished saying yes.", "upper_reach.pact_made": "Then stand as we stand. Nothing will move you easily again.",
    "upper_reach_wares": "Lamps that never go out, stone that never stains. The good things are for friends. Come back as one.",
    "upper_reach_tower": "Four floors. An orchard, a shallow sea, a storm that has stopped, and the hall. Each has a keeper, and the way up stays shut while it lives. Whatever keeps the fourth has kept it chained to four pillars.",
    "upper_reach_home": "South and east, along the bridges, to the last island. There the light falls all the way down to your own sky. Step off with it.",
    # below
    "devil_elder.first": "Fell, did you. Everyone here fell. I am Varrokh. Drink something, you are smoking.", "devil_elder.again": "Not burnt yet. You learn.",
    "devil_trader.first": "Ashwater first. Everything else second. I sell to the living, so I like you living.", "devil_trader.again": "How's the skin? Peeling? Buy the flask.",
    "devil_keeper.first": "Tower's north. It goes down. You will not like the third floor.", "devil_keeper.again": "Came back up. Huh.",
    "under_reach.chat.0": "Nothing mends by itself down here. Eat, drink, or go without.", "under_reach.chat.1": "The listeners have no eyes. Walk softly and they walk past you.",
    "under_reach.chat.2": "Stay off the glowing cracks. Or creep over them, if you must.", "under_reach.chat.3": "The Halcyar say they are sorry. They say it from very far up.",
    "under_reach.chat.4": "Town's cool because we keep it cool. Out there, count your minutes.", "under_reach.chat.5": "There's an empty hall at the bottom. Something is going to hang in it. We don't ask.",
    "under_reach.hostile": "Your name's on the wall. The wrong wall. Out.", "under_reach_people": "Cindral. We held the fire back from your sea floor, once, with chains. Then they stopped sending chains.",
    "under_reach_others": "The Halcyar? They watched. That's their whole trade. Whoever is dear to them gets no warm word from us.",
    "under_reach.hunt": "The hunters come up to the walls again. Send %s of them back to the ash.", "under_reach.goods": "Every link lost is a link we can't hang. Bring %s of these: %s.",
    "under_reach.hunt_more": "%s to go. They won't walk here by themselves. Well, they will.", "under_reach.goods_more": "Short by %s.", "under_reach.thanks": "Good. That gets remembered. Here.",
    "under_reach.pact": "We could put your name on a link. It doesn't come off. The ones upstairs will turn their faces away, and you'll never sweat down here again.", "under_reach.pact_made": "Hear that? That's your link going on. Welcome to the chain.",
    "under_reach_wares": "Flasks, lamps, brick. The hook on the wall is not for sale to strangers.",
    "under_reach_tower": "Four floors down. Ash, iron, black water, and then a hall with nothing in it. Kill what keeps a floor or stay on it. The third one's dark. Take light, and don't follow any you didn't bring.",
    "under_reach_home": "South and east there's a shaft that breathes. Step in and it throws you clean up into your own sea. Hold your breath at the end.",
}
many("dialogue.projectzero.reach.", D)
many("dialogue.projectzero.reach.option.", {
    "pilot_years": "How long did you fly?", "pilot_light": "Did you ever see anything odd up there?", "pilot_captain": "Who flies it now?", "mechanic_plane": "How high can it go?", "mechanic_door": "Is the cockpit locked?",
    "mechanic_key": "The pilot saw a light. The cleaner found a feather.", "cleaner_work": "What do you do here?", "cleaner_hold": "Found anything lately?", "cleaner_handle": "What about the cabin door?",
    "traveller_wait": "Who are you waiting for?", "traveller_flight": "What happened on that flight?", "captain_light": "I know about the light above the clouds.", "captain_force": "Get out of that seat.",
    "quest_hunt": "Is there anything to hunt?", "quest_goods": "Is there anything to bring?", "quest_done": "About that errand.", "pact": "I want to be one of yours.", "pact_yes": "Yes.", "trade": "Show me your goods.",
    "upper_reach_people": "Who are you?", "upper_reach_others": "And those below?", "upper_reach_wares": "What do you sell?", "upper_reach_tower": "What is in the tower?", "upper_reach_home": "How do I get home?",
    "under_reach_people": "Who are you?", "under_reach_others": "And those above?", "under_reach_wares": "What do you sell?", "under_reach_tower": "What is in the tower?", "under_reach_home": "How do I get home?",
    "keeper_walk": "Take me to the tower.", "more": "Anything else?"})


def main():
    lines = json.loads(LANG.read_text(encoding="utf-8"))
    for k in T:
        lines.pop(k, None)
    lines.update(T)
    LANG.write_text(json.dumps(lines, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(len(T), "lines")


if __name__ == "__main__":
    main()
