# Testing

Useful Hats has two automated test levels. Both run in CI for every loader (Fabric, Forge, NeoForge) on every pull
request and on pushes to version branches and release tags, and turn the build red on failure. Pushes to branches
with a `/` in their name (e.g. `feature/...`) do not start the CI themselves (the branch filter `*` does not match
`/`), only their pull request does. Pushes and pull requests that only change Markdown files (`**/*.md`) do not start
the CI.

| Level | What it checks | Where it runs |
|---|---|---|
| **GameTests** | Every feature of the mod (see table below) in a real game test server | Gradle (`runGameTestServer`), development environment |
| **Server start test** | The built release jar starts cleanly on a real dedicated server, with and without the optional integrations, with the build and the minimum versions of loader and dependencies (and weekly with the newest versions) | Docker image [itzg/minecraft-server](https://github.com/itzg/docker-minecraft-server) |

In CI (`.github/workflows/cicd-workflow.yml`) the game tests run in the build job right after `./gradlew build`, so
they reuse the Minecraft setup and the compiled classes of the build. The server start test runs after the build (it
needs the release jars), and publishing on a tag only starts when build, game tests and server start test succeeded.
Once a week (`.github/workflows/server-starttest-newest.yml`, also startable manually) the server start test runs with
the newest loader and dependency versions. It does not block releases, but shows when a new loader or dependency
release breaks the mod. GitHub runs scheduled workflows only on the default branch (`26.x`), so the older version
branches (`26.1`, `1.21`, `1.20`, ...) never get the weekly run; start it manually (`workflow_dispatch`) on such a
branch if needed. GitHub deactivates scheduled workflows of public repositories after 60 days without activity in the
repository, and mails about failed scheduled runs only go to the user who last changed the cron line. If the weekly
run is deactivated, enable it again in the Actions tab of the repository.

The CI depends on external services: the shared workflows and the server start script are used from `@main` of
[cech12/MinecraftModActions](https://github.com/cech12/MinecraftModActions), the server start test needs Docker Hub
(image `itzg/minecraft-server`) and the Modrinth API (to resolve the dependency versions). If one of them is not
available, the server start test fails and a release on a tag is not published until the run is repeated.

## Running the tests locally

GameTests (Java 25 toolchain is provisioned by Gradle):

```bash
./gradlew runGameTestServer              # all loaders
./gradlew :fabric:runGameTestServer      # one loader
./gradlew :forge:runGameTestServer
./gradlew :neoforge:runGameTestServer
```

The task fails if a test fails or if no test was found. A JUnit report is written to
`<loader>/build/gametest-report.xml`, logs are in `<loader>/runs/gametest/logs/`.

Server start test (needs bash, Docker, curl and Python 3.11+; on Windows use WSL or Git Bash with Docker Desktop). The script is
shared by all mods and lives in [cech12/MinecraftModActions](https://github.com/cech12/MinecraftModActions)
(`scripts/server-starttest.sh`):

```bash
./gradlew build
S=https://raw.githubusercontent.com/cech12/MinecraftModActions/main/scripts/server-starttest.sh
curl -fsSL $S | bash -s -- fabric                        # mod + required mods, build versions
curl -fsSL $S | bash -s -- fabric --with-integrations    # + optional integrations
curl -fsSL $S | bash -s -- fabric --versions minimum     # oldest allowed versions (also: newest)
curl -fsSL $S | bash -s -- forge
curl -fsSL $S | bash -s -- neoforge
```

The server runs with the Minecraft version of `gradle.properties`. `--versions` chooses the loader and dependency
versions, always within the version ranges of the mod metadata (lower and upper bounds): `build` (default) uses the
versions of `gradle.properties`, `minimum` the oldest versions the mod allows (skipped if they equal the build
versions), `newest` the newest versions. The dependencies are read from the metadata of the jar (`fabric.mod.json`,
`mods.toml`, `neoforge.mods.toml`): required dependencies are always installed, optional ones (on Fabric
`recommends`/`suggests`, e.g. ModMenu) only with `--with-integrations`. Mod ids with another name on Modrinth are mapped
centrally in `scripts/server-starttest-mods.txt` of MinecraftModActions. The test fails if the server does not log
"Done" within 10 minutes, stops again right after the start, writes a crash report, logs exceptions, mixin errors or
errors mentioning the mod id, or if the mod or one of its dependencies is not in the mod list of the loader. Known
harmless log lines can be excluded in `scripts/server-starttest.allowlist` (one regex per line, in addition to the
built-in ones of the script). Logs and a summary are written to `.server-starttest/<loader>-<versions>-<mode>/`.
`--with-integrations` is skipped (exit 0) for loaders without optional dependencies (currently Forge).
To reproduce a failure with another loader version, set `STARTTEST_LOADER_VERSION`.

## How the GameTests are organized

```
common/src/gametest/java/.../gametest/          test logic, only vanilla API (shared by all loaders)
  UsefulHatsGameTests                           central list of all test classes
  tests/*Tests                                  the tests, grouped by feature
  Hats                                          names of all hats, players that wear them
  AccessorySlot                                 hat slot of Trinkets (Fabric, NeoForge)
  TestUtils, Resources                          helpers (players, creative tabs, tags; reading of client resources)
  Config, ConfigEnvironment                     change the config for a part of a test or for a whole batch
  KnownIssues                                   marks tests that are known to fail on some loaders ("deactivated")
common/src/gametest/resources/data/usefulhats/
  test_instance/**.json                         one json per test (structure, environment, max ticks)
  test_environment/*.json                       config values used by the tests
  structure/platform.nbt                        5x4x5 test area with a stone floor
<loader>/src/gametest/                          thin adapter: registers the test functions, changes the config
```

Since Minecraft 1.21.5 test functions are a registry and test instances are data pack entries. The adapters only
register the functions; everything else is plain data. On Fabric and Forge the gametest source set is a separate test
mod (`usefulhats_gametest`), on NeoForge it is part of the main mod. It is never part of the release jars.

Every test runs with the default config (environment `default`), independently of a local config file. Tests that only
need other values within one tick use `Config.with("OPTION", value, () -> ...)`, tests that wait for later ticks need
their own environment.

The players of the tests are not part of the level. `Hats.tick` runs everything that the game does in one tick for them
(movement, effects, equipment changes, hats). `effect/mining_hat_in_the_dark` runs in the test environment `night`.
Trinkets is part of the test runtime on Fabric and NeoForge, so the `accessory/*` tests use its real hat slot. They do
nothing on Forge.

### Writing a new test

1. Add a method `public static void myTest(GameTestHelper helper)` to the matching class in `tests/` and register it
   in its `register` method: `tests.add("group/my_test", Class::myTest);`. Call `helper.succeed()` (or use
   `helper.succeedWhen(...)` for tests that need ticks).
2. Add `common/src/gametest/resources/data/usefulhats/test_instance/group/my_test.json` (copy an existing one).
   The meta test `meta/every_test_function_has_an_instance` fails if you forget it or if its `function` names another test.
3. Tests that need other config values use `Config.with` or, if they wait for later ticks, another `environment`
   (`test_environment/*.json`). Tests of one environment run together, different environments never run at the same time.
4. Run `./gradlew runGameTestServer` and make sure the test fails if the feature is broken.
5. Add the test to the feature table below.

Pitfalls: the test area is only 4 blocks high and closed by a barrier ceiling, `GameTestHelper#relativePos` returns
wrong positions for tests without rotation (vanilla bug), and `placeAt` uses the item in the hand of the player.

If a test reveals a bug that cannot be fixed in the same change, wrap the assertion in
`KnownIssues.run(helper, "KI-<n>: <description>", Set.of(Platforms.FORGE), () -> ...)`, add it to "Known issues" and
open an issue. On the listed loaders the test passes (with a warning in the log) while the bug exists and fails as soon
as it is fixed, so the marker is not forgotten. Every failed assertion inside the lambda counts as "the bug is still
there", so only put the assertion of the bug itself into the lambda. Setup and plausibility checks belong before it.

## Features and tests

All test names are relative to `usefulhats:`. Every test runs on Fabric, Forge and NeoForge. Tests marked with KI-n
are affected by a known issue (see below).

### All hats

| Feature | Test(s) |
|---|---|
| Helmets without protection, putting on by right click, piglins like the mining hat | `item/are_registered`, `item/are_put_on_by_right_click` |
| Recipes, unlocking them, coloring | `item/are_crafted`, `item/recipes_are_unlocked`, `item/can_be_dyed` |
| Repair items | `item/can_be_repaired` (KI-1) |
| Possible enchantments | `item/enchantments` |
| Creative tab, names in every shipped language, models and textures | `item/creative_tab`, `item/names_are_translated`, `item/models_and_textures_exist` |
| Tooltips with config values and enchantment | `tooltip/default`, `tooltip/efficiency`, `tooltip/config`, `item/roman_numbers` |
| Durability, breaking, unbreakable hats, disabled damage, creative mode | `durability/is_configurable` (KI-6), `durability/hat_breaks`, `durability/unbreakable`, `durability/damage_can_be_disabled`, `durability/creative_mode` |
| The stocking cap is damaged by chance | `durability/stocking_cap` |
| Only worn hats work, potions have priority, mobs can wear hats | `effect/only_worn_hats_work`, `effect/potions_have_priority`, `effect/mobs_can_wear_hats` |
| Hat slot of Trinkets, also together with a hat on the head | `accessory/slot_accepts_all_hats`, `accessory/hat_works`, `accessory/two_hats`, `accessory/same_hat_twice` |

### Effects

| Feature | Test(s) |
|---|---|
| Aquanaut helmet | `effect/aquanaut_helmet`, `effect/aquanaut_helmet_time` (KI-7) |
| Bunny ears: jumping | `effect/bunny_ears`, `effect/bunny_ears_jump_boost_can_be_disabled` |
| Bunny ears: eating | `food/bunny_ears_eat_faster`, `food/bunny_ears_eat_boost_can_be_disabled`, `food/bunny_ears_other_items` |
| Mining hat: night vision | `effect/mining_hat_in_the_dark`, `effect/mining_hat_in_the_light` |
| Mushroom hat | `food/mushroom_hat`, `food/mushroom_hat_eat_interval` |
| Postman hat | `effect/postman_hat`, `effect/postman_hat_hunger_can_be_disabled` |
| Shulker helmet | `effect/shulker_helmet` |
| Wing helmet: slow falling | `effect/wing_helmet`, `effect/wing_helmet_not_while_flying` |
| Wing helmet: is afraid of monsters | `effect/wing_helmet_is_scared`, `effect/wing_helmet_flies_away` (KI-2) |

### Tools

| Feature | Test(s) |
|---|---|
| Speed of axe, pickaxe, shovel and hoe with every Efficiency level | `tool/speed`, `tool/speed_with_efficiency`, `tool/other_tools_and_blocks` |
| Broken blocks damage the hat | `tool/breaking_blocks_damages_the_hat` |

### Lucky hat, ender helmet, halo

| Feature | Test(s) |
|---|---|
| Luck, Bad Luck after killing and fishing | `lucky_hat/gives_luck`, `lucky_hat/bad_luck_after_killing`, `lucky_hat/bad_luck_after_shooting` (KI-3), `lucky_hat/bad_luck_after_fishing`, `lucky_hat/bad_luck_can_be_disabled`, `lucky_hat/potions` |
| Storing the position | `ender_helmet/stores_the_position`, `ender_helmet/position_is_saved` |
| Teleporting | `ender_helmet/teleports`, `ender_helmet/other_hand` (KI-8), `ender_helmet/creative_mode`, `ender_helmet/without_position`, `ender_helmet/other_items` |
| Impossible positions, other dimensions | `ender_helmet/obstructed_position`, `ender_helmet/other_dimension`, `ender_helmet/other_dimension_can_be_disabled`, `ender_helmet/unknown_dimension` |
| Mobs do not attack the owner of a halo, except bosses and in the Nether | `halo/mobs_do_not_attack`, `halo/mobs_forget_their_target`, `halo/bosses_attack`, `halo/nether`, `halo/zombified_piglins` |
| A halo in the hand has no effect | `halo/in_the_hand` (KI-4) |
| Damage of the halo | `halo/is_damaged`, `halo/is_damaged_after_respawn` (KI-5) |

### Config

| Feature | Test(s) |
|---|---|
| Config defaults, also while the config is not loaded (Forge, NeoForge), and ranges | `config/default_values` (KI-6, KI-7), `config/default_values_while_not_loaded` (KI-7), `config/values_are_limited` (KI-7) |
| Every option changes exactly one value | `config/every_option_is_used` (KI-7) |
| The config screen tooltips (Fabric) show the real defaults and ranges | `config/tooltips_show_defaults_and_ranges` |

On Forge and NeoForge the config system corrects values outside the range when it loads the file. The adapters apply the
same correction, so there the tests check the range of the config definition, not the loading of a file.

### Test setup

| Feature | Test(s) |
|---|---|
| Every test function has a test instance that runs exactly this function | `meta/every_test_function_has_an_instance` |
| Platform name, loaded mods, environment, missing services | `meta/platform_name_matches_the_loader`, `meta/platform_helper`, `meta/missing_service_fails` |
| The release jar starts on a dedicated server, with and without optional integrations | server start test |

## Known issues

These bugs were found by the tests and are not fixed yet. Their tests are marked with `KnownIssues`.

| Id | Loader | Bug | Cause |
|---|---|---|---|
| KI-1 | all | The mining hat cannot be repaired with gold ingots | The code uses the tag `repairs_mining_hat`, the file is called `repairs_mining_helmet.json` |
| KI-2 | all | A scared wing helmet stops flying after at most one second instead of ten | The damage of every second changes the item, so `onUnequippedHatItem` removes the effect |
| KI-3 | Forge | The lucky hat ignores mobs that are killed by arrows and other projectiles | `ModItems#onLivingDropsEvent` uses `getDirectEntity` instead of `getEntity` |
| KI-4 | Fabric | Hats react to being taken into the hand (e.g. mobs forget their target when the player holds a halo) | `LivingEntityMixin#equipmentHasChangedProxy` does not check the slot |
| KI-5 | all | After a respawn the halo is not damaged until the player has lived as long as before. The map of the entities is also never cleared | `HaloItem` stores the last damage by entity, a respawned player has the same id but starts with `tickCount` 0 |
| KI-6 | Forge, NeoForge | The default durability of the straw hat is 600 instead of 300 | The config definition uses `STOCKING_CAP_DURABILITY_DEFAULT` |
| KI-7 | Forge | The aquanaut helmet with Efficiency IV or V only works as long as with Efficiency III, both options are ignored | `getAquanautHelmetEffectTimeWithEfficiency` uses option 3 three times |
| KI-8 | Forge, NeoForge | Teleporting with the ender helmet also uses the item in the other hand | The canceled `RightClickItem` event has the result `PASS`, `setCancellationResult` is missing |

## Code coverage

Every `runGameTestServer` run measures the coverage of the mod classes with JaCoCo and prints it. The html report is in
`<loader>/build/reports/jacoco/gametest/html/index.html`. State of 26.1.2-7.1.1.0:

| Loader | Lines | Instructions | Branches |
|---|---|---|---|
| Fabric | 97.7% | 98.0% | 84.3% |
| Forge | 98.0% | 97.9% | 85.1% |
| NeoForge | 97.9% | 97.8% | 82.9% |

Not measured: the client and integration classes (`client`, `compat`, although Trinkets is tested) and mixins. The rest are
mainly implicit constructors, the production environment, client side branches and the unused `isLightEnabled`.

## Not tested automatically

| Feature | Why | Manual check |
|---|---|---|
| Worn hats, aquanaut overlay, stocking cap in December | Client rendering (textures are checked) | Start `runClient`, wear every hat, also in a trinket slot |
| Messages of the ender helmet in the action bar | Shown by the client | Store a position, block it, use an ender pearl |
| Curios (NeoForge) | Not part of the test runtime | Install Curios, wear a shulker helmet in the head slot |
| Config screen via ModMenu (Fabric) | Client GUI | Mods > Useful Hats > config, change values, reopen |
| Creating and loading the config file | The tests change the config at runtime | Start a server, change the durability in the file, restart, check it |
