#!/bin/zsh
# Tests the mod on each loader, end to end. Run from anywhere:
#
#   tools/test.sh [neoforge|fabric|both] [--no-client]        (default: both)
#
# For each loader:
#   1. release jar   builds mobfarmingsupplies-<version>-<loader>.jar and checks the test code isn't in it
#   2. game tests    runs every game test (common/.../gametest) on the loader's game test server:
#                    data loads, every block, every screen, every crafting recipe, machine behaviour
#   3. keybinds      (in the client run) every key named in the language file is in the Controls
#                    screen, with a name and a named category
#   4. client smoke  (skip 3 and 4 with --no-client) starts the dev client in a copy of a test world,
#                    places every block, frames every item, opens every screen and photographs it
#                    all, then checks the game log for errors
#
# The client run needs a world to copy: <loader>/run/saves/mfs_template (any kind; the test builds
# its own platform in the sky), or set MFS_SMOKE_WORLD to another save folder. A world from an
# older Minecraft version is fine: the copy is marked as this version's (tools/patch_level_dat.py),
# so keep the template to level.dat and data/, with no chunks.
# Everything it writes goes to build/mfs-tests/<loader>/: logs, screenshots and contact sheets.
# Needs Java 25 to run Gradle (set JAVA_HOME, or Homebrew's openjdk@25 is used).
setopt nonomatch
cd "${0:A:h}/.." || exit 2
ROOT=$PWD
: ${JAVA_HOME:=/opt/homebrew/opt/openjdk@25}
export JAVA_HOME
LOADERS=(neoforge fabric)
CLIENT=1
for arg in "$@"; do
  case $arg in
    neoforge|fabric) LOADERS=($arg) ;;
    both) LOADERS=(neoforge fabric) ;;
    --no-client) CLIENT=0 ;;
    *) echo "usage: tools/test.sh [neoforge|fabric|both] [--no-client]"; exit 2 ;;
  esac
done
typeset -a RESULTS
FAILED=0
result() { RESULTS+=("$LOADER|$1|$2|$3"); [[ $2 == FAIL ]] && FAILED=1; }

for LOADER in $LOADERS; do
  OUT=$ROOT/build/mfs-tests/$LOADER
  rm -rf $OUT; mkdir -p $OUT/screenshots
  case $LOADER in
    neoforge) DESCRIPTOR=META-INF/neoforge.mods.toml ;;
    fabric)   DESCRIPTOR=fabric.mod.json ;;
  esac

  # ── 1. Release jar ─────────────────────────────────────────────────────────
  echo "== $LOADER: building the release jar"
  if ./gradlew :${LOADER}:shadowJar -q > $OUT/build.log 2>&1; then
    JAR=$(ls -t $LOADER/build/libs/mobfarmingsupplies-*-$LOADER.jar | head -1)
    LEAKED=$(unzip -l $JAR | grep -c '/gametest/')
    if [[ $LEAKED -eq 0 ]] && unzip -l $JAR | grep -q " $DESCRIPTOR\$"; then
      result "release jar" PASS "${JAR:t}"
    else
      result "release jar" FAIL "${JAR:t}: $LEAKED test files inside, or no $DESCRIPTOR"
    fi
  else
    result "release jar" FAIL "build failed, see build/mfs-tests/$LOADER/build.log"
  fi

  # ── 2. Game tests ──────────────────────────────────────────────────────────
  echo "== $LOADER: running the game tests"
  ./gradlew :${LOADER}:runGameTestServer -q > $OUT/gametest.log 2>&1
  grep -o '\[mfs-screen\] [a-z_]*' $OUT/gametest.log | cut -d' ' -f2 | sort -u > $OUT/screens.txt
  PASSED=$(grep -o 'All [0-9]* required tests passed' $OUT/gametest.log)
  if [[ -n $PASSED ]]; then
    result "game tests" PASS "$PASSED"
  else
    # Each failure: its "<test> failed at ..." line and the problem lines after it.
    awk '/\(Minecraft\) mobfarmingsupplies:[a-z_\/]+ failed/{p=1; sub(/^.*\(Minecraft\) /, ""); print; next}
         /^\[[0-9:]+\] \[/{p=0} p' $OUT/gametest.log > $OUT/gametest-failures.txt
    COUNT=$(grep -o '[0-9]* required tests failed' $OUT/gametest.log)
    result "game tests" FAIL "${COUNT:-did not finish}: see build/mfs-tests/$LOADER/gametest-failures.txt"
  fi

  # ── 3 and 4. Client: keybinds and smoke test ───────────────────────────────
  [[ $CLIENT -eq 1 ]] || continue
  echo "== $LOADER: running the client smoke test (a game window opens for a few minutes)"
  RUN=$LOADER/run
  SAVES=$RUN/saves
  TEMPLATE=${MFS_SMOKE_WORLD:-$SAVES/mfs_template}
  if [[ ! -f $TEMPLATE/level.dat ]]; then
    result "keybinds" FAIL "no test world at $TEMPLATE (make any world named mfs_template in the $LOADER dev client)"
    result "client smoke" FAIL "no test world at $TEMPLATE"
    continue
  fi
  mkdir -p $SAVES
  rm -rf $SAVES/mfs_smoke; cp -R $TEMPLATE $SAVES/mfs_smoke; rm -f $SAVES/mfs_smoke/session.lock
  # The run folders are shared by every branch: mark the copy as this version's world, or quick
  # play stops at the "last played in an older version" screen.
  MCVER=$(grep '^minecraft_version=' gradle.properties | cut -d= -f2)
  python3 -I tools/patch_level_dat.py $SAVES/mfs_smoke ~/.gradle/caches/fabric-loom/$MCVER/minecraft-client.jar \
    > $OUT/world.log 2>&1 || echo "  (couldn't patch the world's version: see build/mfs-tests/$LOADER/world.log)"
  rm -f $RUN/screenshots/smoke_*.png $RUN/logs/latest.log
  [[ -f $RUN/options.txt ]] && sed -i '' 's/^tutorialStep:.*/tutorialStep:none/' $RUN/options.txt
  # NeoForge 26.2+ stops on a "mods loaded with warnings" screen: turn it off for this run.
  NEOCFG=$RUN/config/neoforge-client.toml
  [[ -f $NEOCFG ]] && cp $NEOCFG $OUT/neoforge-client.toml.saved && sed -i '' 's/^\( *\)showLoadWarnings = true/\1showLoadWarnings = false/' $NEOCFG
  python3 -I tools/client_smoke.py $OUT/smoke-commands.txt $OUT/screens.txt > $OUT/smoke-plan.txt
  MFS_DEV_COMMANDS=$OUT/smoke-commands.txt ./gradlew :${LOADER}:runClient \
    --args="--quickPlaySingleplayer mfs_smoke" -q > $OUT/client-gradle.log 2>&1 &
  GRADLE_PID=$!
  # Some versions' clients hang while closing after "Dev commands done", and a stuck screen would
  # hang forever: give it a minute to close after the commands finish, 20 minutes in all.
  START=$SECONDS; DONE_AT=0
  while kill -0 $GRADLE_PID 2>/dev/null; do
    if [[ $DONE_AT -eq 0 ]] && grep -q 'Dev commands done' $RUN/logs/latest.log 2>/dev/null; then DONE_AT=$SECONDS; fi
    if (( (DONE_AT > 0 && SECONDS - DONE_AT > 60) || SECONDS - START > 1200 )); then
      (( DONE_AT > 0 )) || echo "  (the client ran for 20 minutes without finishing: stopped it)"
      pkill -f "dli.env=client.*$ROOT|$ROOT.*dli.env=client" 2>/dev/null
      sleep 5; kill $GRADLE_PID 2>/dev/null
      break
    fi
    sleep 2
  done
  wait $GRADLE_PID 2>/dev/null
  [[ -f $OUT/neoforge-client.toml.saved ]] && cp $OUT/neoforge-client.toml.saved $NEOCFG
  cp $RUN/logs/latest.log $OUT/client.log 2>/dev/null

  # Keybinds: one "CHECKKEYS ok" per key the language file names, and no CHECKKEYS errors.
  KEYS=$(grep -o '^CHECKKEYS .*' $OUT/smoke-commands.txt | wc -w | tr -d ' '); KEYS=$((KEYS - 1))
  OK=$(grep -c 'CHECKKEYS ok ' $OUT/client.log 2>/dev/null)
  BAD=$(grep -E 'CHECKKEYS (missing|bad) ' $OUT/client.log 2>/dev/null | sed 's/^.*CHECKKEYS //')
  if [[ $KEYS -gt 0 && $OK -eq $KEYS && -z $BAD ]]; then
    result "keybinds" PASS "all $KEYS keys in the Controls screen"
  elif [[ -n $BAD ]]; then
    result "keybinds" FAIL "$OK of $KEYS ok: ${BAD//$'\n'/; }"
  else
    result "keybinds" FAIL "$OK of $KEYS ok: the check didn't run (see build/mfs-tests/$LOADER/client.log)"
  fi

  cp $RUN/screenshots/smoke_*.png $OUT/screenshots/ 2>/dev/null
  SHOTS=$(ls $OUT/screenshots/*.png 2>/dev/null | wc -l | tr -d ' ')
  EXPECTED=$(grep -c '^SCREENSHOT' $OUT/smoke-commands.txt)
  python3 -I tools/check_client_log.py $OUT/client.log > $OUT/client-problems.txt
  LOGSTATUS=$?
  if [[ $SHOTS -gt 0 ]]; then
    (cd $OUT/screenshots && python3 -I $ROOT/tools/contact_sheet.py $OUT/sheet_world 2 900 smoke_blocks_*.png smoke_items_*.png > /dev/null
     ls smoke_screen_*.png > /dev/null 2>&1 && python3 -I $ROOT/tools/contact_sheet.py $OUT/sheet_screens 3 640 smoke_screen_*.png > /dev/null)
  fi
  if [[ $SHOTS -eq $EXPECTED && $LOGSTATUS -eq 0 ]]; then
    result "client smoke" PASS "$SHOTS screenshots, clean log (look at build/mfs-tests/$LOADER/sheet_*.png)"
  else
    result "client smoke" FAIL "$SHOTS of $EXPECTED screenshots; $(tail -1 $OUT/client-problems.txt | sed "s#$ROOT/##"): see build/mfs-tests/$LOADER/client-problems.txt"
  fi
done

# ── Summary ──────────────────────────────────────────────────────────────────
echo
printf '%-9s %-14s %-5s %s\n' LOADER STEP RESULT DETAILS
for r in $RESULTS; do
  printf '%-9s %-14s %-5s %s\n' "$(echo $r | cut -d'|' -f1)" "$(echo $r | cut -d'|' -f2)" "$(echo $r | cut -d'|' -f3)" "${r##*|}"
done
exit $FAILED
