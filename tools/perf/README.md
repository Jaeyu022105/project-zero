# Frame timing

Measures what each part of a frame costs the processor and the graphics card (`client/FrameTimer`), unattended.

1. Make a folder for the test, such as `run/perf`, with a copy of `options.txt` (`enableVsync:false`, `maxFps:260`,
   `pauseOnLostFocus:false`), `config/` and `saves/<world>`. Nothing in the real `run/` is touched.
2. Set `PZ_RUN` to that folder and `PZJ` to
   `-Dprojectzero.autotest.world=<world> -Dprojectzero.autotest.script=<full path of a script>`.
3. `gradlew runClient -I tools/perf/perf.gradle`. The game opens the world, runs the script and closes.
4. The results are the `[Perf]` lines in `logs/latest.log`.

A script line is `<delay in ticks> <command>`. Besides commands: `!perf <name>` starts measuring, `!perf` stops,
`!set <client setting> <true|false>` and `!set renderDistance <n>` change a setting, `!shot <name>`, `!quit`.
Use `tp @s` with fixed spots so that two runs can be compared.
