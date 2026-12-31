# tools/scene: build a city and look at it without the game

`CityDump.java` starts Minecraft's and the mod's classes without a game, plans a Tier 3-4 city on made-up coastal land, builds one square of it with the real planner, terrain builder and building recipes chunk by chunk, checks it, and writes the blocks to a text file. `scene_preview.py` renders that file (or any hand-written list of blocks) with the real vanilla and mod models.

## Run

1. `sh ./gradlew compileJava --no-daemon`
2. Get the compile classpath once. Save this as `cp.gradle` outside the repo, then run `sh ./gradlew -I cp.gradle printCp -q --no-daemon` and keep the last line as `$CP`:
   ```groovy
   allprojects { afterEvaluate { task printCp { doLast { println sourceSets.main.runtimeClasspath.asPath } } } }
   ```
3. Compile and run (tier, seed, output, then optionally centre x, centre z, radius):
   ```sh
   javac -nowarn -proc:none -cp "build/sourcesSets/main:$CP" -d /tmp/cd tools/scene/CityDump.java
   java -Xmx3g -cp "/tmp/cd:src/main/resources:build/sourcesSets/main:$CP" CityDump 3 5 /tmp/city.txt 20 -30 60
   ```
   `-Dsteep=true` raises the land straight out of the water. `-Dcontinent=2` builds the second continent's town of that tier (any tier from 1). `-Dfocus=keep` centres the square on the first building of that type.
4. Render. It needs Playwright with Chromium, a copy of the `three` npm package (0.170), and Forge's `client-extra.jar` from the Gradle cache for the vanilla models:
   ```sh
   NODE_PATH=$(npm root -g) python3 tools/scene/scene_preview.py /tmp/city.txt OUTDIR client-extra.jar path/to/three view:0,85,-110:10,64,-50:60
   ```
   A view is `name:eye x,y,z:target x,y,z:field of view`.

## One house at a time

`HouseDump.java` (compile it together with `CityDump.java`) builds the old houses of DESIGN §50 and walks through them: `java ... com.projectzero.worldgen.civ.building.HouseDump OUTDIR plains_meadow SEED [house ids]`. `-Dfacing=east` turns them, `-Dpieces=true` builds chunk by chunk. A `CHECK floor` line that misses one or two cells is a corner behind furniture or stairs. `CityDump` with `-Dlots=true` only counts the buildings of a town's plan.

## Reading the result

- `failures {}` must be empty. A line starting `CHECK` is something to look at: a rail joined to air, a rail over nothing, a bed marker with no bed. A single `lone rail` is usually a one-block corner.
- Buildings are cut off at the edge of the square, so roof strips can hang in the air there.

## Limits

Tags are not loaded, so code that asks for a block tag gets "no". There are no entities, no block entities and no light. It does not replace a look in the game.
