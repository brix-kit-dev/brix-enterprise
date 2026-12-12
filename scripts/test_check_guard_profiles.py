"""Tests for the plugin module check (standard-link plan queue item 25, D196-D198, D200, D202), after brix's
RepositoryGuardProfilesTest, and for the test jars' check (standard-link plan D253)."""

from __future__ import annotations

import contextlib
import importlib.util
import io
import sys
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory


MODULE_PATH = Path(__file__).with_name("check_guard_profiles.py")
SPEC = importlib.util.spec_from_file_location("check_guard_profiles", MODULE_PATH)
assert SPEC is not None and SPEC.loader is not None
GUARD = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = GUARD
SPEC.loader.exec_module(GUARD)

REPOSITORY = MODULE_PATH.resolve().parent.parent
TEST = "src/test/java/fixture/ArchitectureTest.java"
MANIFEST = GUARD.MANIFEST
DESCRIPTOR = GUARD.DESCRIPTOR
LEGACY = GUARD.LEGACY
FROZEN = GUARD.FROZEN
OPERATIONAL = GUARD.OPERATIONAL
CONTRACT = GUARD.CONTRACT
PLUGIN = "META-INF/services/io.runtime.sdk.plugin.BrixPlugin"


def write(path: Path, content: str) -> None:
    """Write a file, creating its directories."""

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")


def module(repository: Path, path: str) -> Path:
    """A module whose pom inherits the group io.brix.app and is named after the last part of its path."""

    directory = repository / path
    write(
        directory / "pom.xml",
        '<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion><parent><groupId>'
        "io.brix.app</groupId><artifactId>plugins</artifactId><version>1.0.0</version></parent><artifactId>"
        f"{directory.name}</artifactId></project>\n",
    )
    return directory


def pom(repository: Path, path: str, parent: str | None, body: str) -> Path:
    """A module of group io.brix.app named after the last part of its path, with the given parent
    ('<groupId>:<artifactId>', or None) and the given XML after its artifactId."""

    directory = repository / path
    inherits = ""
    if parent is not None:
        group, artifact = parent.split(":")
        inherits = (
            f"<parent><groupId>{group}</groupId><artifactId>{artifact}</artifactId><version>1.0.0</version></parent>"
        )
    write(
        directory / "pom.xml",
        '<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>'
        f"{inherits}<groupId>io.brix.app</groupId><artifactId>{directory.name}</artifactId>{body}</project>\n",
    )
    return directory


def dependencies(*entries: str) -> str:
    """A <dependencies> element, each dependency 'groupId:artifactId[:scope[:optional]]'."""

    xml = "<dependencies>"
    for entry in entries:
        group, artifact, *rest = entry.split(":")
        scope = f"<scope>{rest[0]}</scope>" if rest and rest[0] else ""
        optional = "<optional>true</optional>" if rest[1:] == ["optional"] else ""
        xml += (
            f"<dependency><groupId>{group}</groupId><artifactId>{artifact}</artifactId><version>1.0.0</version>"
            f"{scope}{optional}</dependency>"
        )
    return xml + "</dependencies>"


def manifest_text(*entries: str) -> str:
    """A plugin manifest, each entry '<artifactId> as <moduleKind>' in group io.brix.app."""

    text = "apiVersion: brix.io/v1\nkind: Plugin\nmodules:\n"
    for entry in entries:
        artifact, kind = entry.split(" as ")
        text += f"  - groupId: io.brix.app\n    artifactId: {artifact}\n    version: 1.0.0\n    moduleKind: {kind}\n"
    return text


def manifest(directory: Path, *entries: str) -> None:
    """The plugin manifest of a module."""

    write(directory / MANIFEST, manifest_text(*entries))


def guard_test(*profiles: str) -> str:
    """A guard test class that imports the module's classes and runs the given profiles."""

    test = "@AnalyzeClasses(locations = ModuleClasses.class)\nclass ArchitectureTest {\n"
    for profile in profiles:
        test += f"\n    @ArchTest\n    static final ArchTests {profile.upper()} = BrixArchitectureRules.{profile}();\n"
    return test + "}\n"


def test(directory: Path, source: str) -> None:
    """The module's guard test."""

    write(directory / TEST, "package fixture;\n\n" + source)


def main_class(directory: Path, class_name: str) -> None:
    """A main class of the module."""

    package, _, simple = class_name.rpartition(".")
    write(
        directory / "src/main/java" / (class_name.replace(".", "/") + ".java"),
        f"package {package};\n\npublic class {simple} {{\n}}\n",
    )


def missing(path: str, kind: str) -> str:
    return GUARD.missing(path, kind)


def foreign(path: str, kind: str, profile: str) -> str:
    return f"{path} ({kind}): {TEST} calls {profile}(), the profile of another moduleKind"


def unlisted(path: str, package: str) -> str:
    return GUARD.unlisted(path, package)


class CheckGuardProfilesTest(unittest.TestCase):
    """The check names each module's kind from the metadata and finds every module without its kind's profile, every
    api module that depends on more than the contract and its list freezes, and every api or core module that
    registers with ServiceLoader or Spring."""

    # A failing case on this repository prints every problem: in CI its step is the only one that shows them.
    maxDiff = None

    def test_every_plugin_module_of_this_repository_runs_the_profile_of_its_kind(self) -> None:
        result = GUARD.scan(REPOSITORY)
        self.assertEqual(
            set(GUARD.PLUGIN_KINDS),
            set(result.kinds.values()),
            "the check finds a module of each plugin kind in this repository",
        )
        self.assertEqual([], result.problems)

    def test_every_api_module_of_this_repository_depends_only_on_the_contract_and_what_its_list_freezes(self) -> None:
        self.assertEqual([], GUARD.scan(REPOSITORY).dependencies)

    def test_no_api_or_core_module_of_this_repository_registers_with_service_loader_or_spring(self) -> None:
        self.assertEqual([], GUARD.scan(REPOSITORY).registrations)

    def test_every_module_of_this_repository_declares_each_test_jar_in_test_scope(self) -> None:
        result = GUARD.scan(REPOSITORY)
        self.assertEqual([], result.test_jars)
        self.assertGreater(result.modules, 50, "the check reads every module of this repository, the host's too")

    def test_a_test_jar_is_declared_in_test_scope_wherever_a_pom_declares_it(self) -> None:
        orchestrator = "<groupId>io.brix</groupId><artifactId>runtime-orchestrator</artifactId><version>3.2.0</version>"
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            pom(
                repository,
                "host/host-test-scope",
                None,
                f"<dependencies><dependency>{orchestrator}<type>test-jar</type><scope>test</scope></dependency>"
                f"<dependency>{orchestrator}<classifier>tests</classifier><scope>test</scope></dependency>"
                f"<dependency>{orchestrator}</dependency></dependencies>",
            )
            self.assertEqual([], GUARD.scan(repository).test_jars, "test scope, and the main jar in any scope")

            pom(
                repository,
                "host/host-shell",
                None,
                f"<dependencies><dependency>{orchestrator}<type>test-jar</type></dependency>"
                f"<dependency>{orchestrator}<classifier>tests</classifier><scope>runtime</scope></dependency>"
                "</dependencies>"
                "<dependencyManagement><dependencies>"
                f"<dependency>{orchestrator}<type>test-jar</type><scope>compile</scope></dependency>"
                "</dependencies></dependencyManagement>"
                "<profiles><profile><id>local</id><dependencies>"
                f"<dependency>{orchestrator}<type>test-jar</type><scope>provided</scope></dependency>"
                "</dependencies></profile></profiles>",
            )
            self.assertEqual(
                [
                    "host/host-shell: declares the test jar of io.brix:runtime-orchestrator in <dependencies> of the "
                    "profile local with scope provided",
                    "host/host-shell: declares the test jar of io.brix:runtime-orchestrator in <dependencies> with "
                    "no scope",
                    "host/host-shell: declares the test jar of io.brix:runtime-orchestrator in <dependencies> with "
                    "scope runtime",
                    "host/host-shell: declares the test jar of io.brix:runtime-orchestrator in "
                    "<dependencyManagement> with scope compile",
                ],
                GUARD.scan(repository).test_jars,
            )

    def test_a_plugin_module_runs_the_profile_of_its_kind(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/booking/booking-api")
            core = module(repository, "plugins/booking/booking-core")
            server = module(repository, "plugins/booking/booking-server")
            manifest(
                server, "booking-api as plugin-api", "booking-core as plugin-core", "booking-server as plugin-server"
            )
            test(core, "@Disabled\n" + guard_test("coreProfileV2"))
            test(
                server,
                guard_test("pluginProfile").replace(
                    "locations = ModuleClasses.class", 'packages = "io.brix.app.booking"'
                ),
            )

            self.assertEqual(
                [
                    missing("plugins/booking/booking-api", "plugin-api"),
                    missing("plugins/booking/booking-core", "plugin-core"),
                    missing("plugins/booking/booking-server", "plugin-server"),
                ],
                GUARD.scan(repository).problems,
            )

            test(api, guard_test("pluginApiProfile"))
            test(core, guard_test("coreProfileV2"))
            test(server, guard_test("pluginProfile"))
            result = GUARD.scan(repository)
            self.assertEqual([], result.problems)
            self.assertEqual(
                {
                    "plugins/booking/booking-api": "plugin-api",
                    "plugins/booking/booking-core": "plugin-core",
                    "plugins/booking/booking-server": "plugin-server",
                },
                result.kinds,
            )

    def test_a_test_that_calls_the_profile_of_another_kind_fails(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/rooms/rooms-api")
            core = module(repository, "plugins/rooms/rooms-core")
            server = module(repository, "plugins/rooms/rooms-server")
            manifest(server, "rooms-api as plugin-api", "rooms-core as plugin-core", "rooms-server as plugin-server")
            test(api, guard_test("pluginProfile"))
            test(core, guard_test("pluginProfile", "commonsProfile"))
            test(server, guard_test("pluginProfile", "pluginApiProfile"))

            self.assertEqual(
                [
                    missing("plugins/rooms/rooms-api", "plugin-api"),
                    foreign("plugins/rooms/rooms-api", "plugin-api", "pluginProfile"),
                    foreign("plugins/rooms/rooms-server", "plugin-server", "pluginApiProfile"),
                ],
                GUARD.scan(repository).problems,
            )

    def test_the_operational_descriptor_names_an_operational_module(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            admin = module(repository, "platform/admin")
            write(admin / DESCRIPTOR, "moduleKind: platform-operational\nmetadata:\n  id: admin\n")
            test(admin, guard_test("operationalProfile"))
            console = module(repository, "platform/console")
            write(console / DESCRIPTOR, "moduleKind: platform-operational\n")
            test(console, guard_test("pluginProfile"))
            write(module(repository, "platform/jobs") / DESCRIPTOR, "moduleKind: plugin-core\n")

            result = GUARD.scan(repository)
            self.assertEqual(
                [
                    missing("platform/console", OPERATIONAL),
                    foreign("platform/console", OPERATIONAL, "pluginProfile"),
                    f"platform/jobs/{DESCRIPTOR}: moduleKind is plugin-core, not platform-operational (HOST-014)",
                ],
                result.problems,
            )
            self.assertEqual({"platform/admin": OPERATIONAL, "platform/console": OPERATIONAL}, result.kinds)

    def test_a_module_with_main_classes_under_a_plugin_root_has_a_kind(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            core = module(repository, "plugins/rooms/rooms-core")
            main_class(core, "io.brix.app.rooms.core.Room")
            main_class(module(repository, "plugins/rooms/rooms-web"), "io.brix.enterprise.app.rooms.web.RoomsPage")
            server = module(repository, "plugins/rooms/rooms-server")
            manifest(server, "rooms-server as plugin-server", "rooms-web as ui-web")
            test(server, guard_test("pluginProfile"))
            main_class(module(repository, "platform/clock"), "io.brix.platform.clock.Clock")
            main_class(module(repository, "samples/lookalike"), "io.brix.samplesextra.Lookalike")

            self.assertEqual(
                [
                    unlisted("plugins/rooms/rooms-core", "io.brix.app.rooms.core"),
                    unlisted("plugins/rooms/rooms-web", "io.brix.enterprise.app.rooms.web"),
                ],
                GUARD.scan(repository).problems,
            )

            manifest(server, "rooms-server as plugin-server", "rooms-core as plugin-core", "rooms-web as ui-web")
            test(core, guard_test("pluginProfile"))
            self.assertEqual(
                [unlisted("plugins/rooms/rooms-web", "io.brix.enterprise.app.rooms.web")],
                GUARD.scan(repository).problems,
            )

    def test_a_manifest_entry_names_a_module_of_the_repository_with_one_kind(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            rooms = module(repository, "plugins/rooms/rooms-server")
            test(rooms, guard_test("pluginProfile"))
            manifest(
                rooms, "rooms-server as plugin-server", "rooms-api as plugin-api", "rooms-contract as shared-contract"
            )
            manifest(module(repository, "plugins/beds/beds-server"), "rooms-server as plugin-core")

            self.assertEqual(
                [
                    f"plugins/rooms/rooms-server/{MANIFEST}: lists io.brix.app:rooms-api as plugin-api, but no module "
                    "of this repository has these coordinates",
                    f"plugins/rooms/rooms-server: named with two moduleKinds, plugin-core by plugins/beds/beds-server/"
                    f"{MANIFEST} and plugin-server by plugins/rooms/rooms-server/{MANIFEST}",
                ],
                GUARD.scan(repository).problems,
            )

    def test_the_legacy_list_names_old_plugin_modules_with_their_kind(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/carousel/carousel-api")
            core = module(repository, "plugins/carousel/carousel-core")
            server = module(repository, "plugins/carousel/carousel-server")
            main_class(api, "io.brix.enterprise.app.carousel.dto.BannerDTO")
            main_class(core, "io.brix.enterprise.app.carousel.CarouselService")
            main_class(server, "io.brix.enterprise.app.carousel.config.CarouselAutoConfiguration")
            test(api, guard_test("pluginApiProfile"))
            test(core, guard_test("pluginProfile"))
            write(
                repository / LEGACY,
                "# The old plugins' modules (EX-2026-015)\n\n"
                "io.brix.app:carousel-api plugin-api\n"
                "io.brix.app:carousel-core   plugin-core  # its own comment\n"
                "io.brix.app:carousel-server plugin-server\n",
            )

            result = GUARD.scan(repository)
            self.assertEqual([missing("plugins/carousel/carousel-server", "plugin-server")], result.problems)
            self.assertEqual(
                {
                    "plugins/carousel/carousel-api": "plugin-api",
                    "plugins/carousel/carousel-core": "plugin-core",
                    "plugins/carousel/carousel-server": "plugin-server",
                },
                result.kinds,
            )
            self.assertEqual(
                {"plugins/carousel/carousel-api", "plugins/carousel/carousel-core", "plugins/carousel/carousel-server"},
                result.legacy,
            )

            test(server, guard_test("pluginProfile"))
            write(
                repository / LEGACY,
                "io.brix.app:carousel-api plugin-api\n"
                "io.brix.app:carousel-api plugin-api\n"
                "io.brix.app:carousel-core\n"
                "io.brix.app:carousel-server ui-web\n"
                "io.brix.app:carousel-shared plugin-api\n",
            )
            self.assertEqual(
                [
                    unlisted("plugins/carousel/carousel-core", "io.brix.enterprise.app.carousel"),
                    unlisted("plugins/carousel/carousel-server", "io.brix.enterprise.app.carousel.config"),
                    f"{LEGACY}:2: lists io.brix.app:carousel-api again",
                    f"{LEGACY}:3: 'io.brix.app:carousel-core' is not '<groupId>:<artifactId> <moduleKind>'",
                    f"{LEGACY}:4: io.brix.app:carousel-server as ui-web, which is not plugin-api, plugin-core or "
                    "plugin-server",
                    f"{LEGACY}:5: lists io.brix.app:carousel-shared as plugin-api, but no module of this repository "
                    "has these coordinates",
                ],
                GUARD.scan(repository).problems,
            )

    def test_a_module_that_a_manifest_names_leaves_the_legacy_list(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/carousel/carousel-api")
            server = module(repository, "plugins/carousel/carousel-server")
            test(api, guard_test("pluginApiProfile"))
            test(server, guard_test("pluginProfile"))
            manifest(server, "carousel-api as plugin-api", "carousel-server as plugin-server")
            write(
                repository / LEGACY,
                "io.brix.app:carousel-api plugin-api\nio.brix.app:carousel-server plugin-core\n",
            )

            result = GUARD.scan(repository)
            self.assertEqual(
                [
                    f"plugins/carousel/carousel-api: plugins/carousel/carousel-server/{MANIFEST} names it, so its line "
                    f"in {LEGACY} goes (exemption EX-2026-015)",
                    f"plugins/carousel/carousel-server: plugins/carousel/carousel-server/{MANIFEST} names it, so its "
                    f"line in {LEGACY} goes (exemption EX-2026-015)",
                ],
                result.problems,
            )
            self.assertEqual(
                {"plugins/carousel/carousel-api": "plugin-api", "plugins/carousel/carousel-server": "plugin-server"},
                result.kinds,
            )
            self.assertEqual(set(), result.legacy)

    def test_an_api_module_and_its_parent_poms_declare_nothing_but_the_contract_outside_test_scope(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            pom(
                repository,
                "plugins/rooms",
                None,
                dependencies("org.projectlombok:lombok:provided", "org.junit.jupiter:junit-jupiter:test"),
            )
            pom(
                repository,
                "plugins/rooms/rooms-api",
                "io.brix.app:rooms",
                dependencies(
                    CONTRACT,
                    "jakarta.validation:jakarta.validation-api",
                    "com.fasterxml.jackson.core:jackson-annotations::optional",
                    "io.brix:runtime-contract-generator:test",
                )
                + "<profiles><profile><id>docs</id>"
                + dependencies("io.swagger.core.v3:swagger-annotations:runtime")
                + "</profile></profiles>",
            )
            pom(
                repository,
                "plugins/rooms/rooms-core",
                "io.brix.app:rooms",
                dependencies("io.brix.app:rooms-api", CONTRACT, "jakarta.persistence:jakarta.persistence-api"),
            )
            manifest(
                pom(repository, "plugins/rooms/rooms-server", "io.brix.app:rooms", ""),
                "rooms-api as plugin-api",
                "rooms-core as plugin-core",
                "rooms-server as plugin-server",
            )
            beds = pom(
                repository, "plugins/beds-api", "org.example:outside-parent", dependencies(CONTRACT + ":provided")
            )
            manifest(beds, "beds-api as plugin-api")

            self.assertEqual(
                [
                    "plugins/beds-api (plugin-api): inherits from org.example:outside-parent, which is no module of "
                    "this repository, so what it inherits cannot be checked",
                    "plugins/rooms/rooms-api (plugin-api): depends on com.fasterxml.jackson.core:jackson-annotations "
                    "(compile, optional), declared by its pom",
                    "plugins/rooms/rooms-api (plugin-api): depends on io.swagger.core.v3:swagger-annotations "
                    "(runtime), declared by its pom",
                    "plugins/rooms/rooms-api (plugin-api): depends on jakarta.validation:jakarta.validation-api "
                    "(compile), declared by its pom",
                    "plugins/rooms/rooms-api (plugin-api): depends on org.projectlombok:lombok (provided), declared by "
                    "the parent pom plugins/rooms",
                ],
                GUARD.scan(repository).dependencies,
            )

    def test_an_api_modules_list_freezes_what_its_poms_declared_and_only_shrinks(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            pom(repository, "plugins/rooms", None, dependencies("org.projectlombok:lombok:provided"))
            api = pom(
                repository,
                "plugins/rooms/rooms-api",
                "io.brix.app:rooms",
                dependencies(
                    CONTRACT,
                    "jakarta.validation:jakarta.validation-api",
                    "com.fasterxml.jackson.core:jackson-annotations::optional",
                ),
            )
            pom(repository, "plugins/rooms/beds-api", "io.brix.app:rooms", dependencies(CONTRACT))
            manifest(api, "rooms-api as plugin-api", "beds-api as plugin-api")
            write(
                api / FROZEN,
                "# What rooms-api declared (EX-2026-014)\n\n"
                "org.projectlombok:lombok provided\n"
                "jakarta.validation:jakarta.validation-api   compile  # its own comment\n"
                "com.fasterxml.jackson.core:jackson-annotations compile optional\n",
            )

            result = GUARD.scan(repository)
            self.assertEqual(
                [
                    "plugins/rooms/beds-api (plugin-api): depends on org.projectlombok:lombok (provided), declared by "
                    "the parent pom plugins/rooms"
                ],
                result.dependencies,
            )
            self.assertEqual({"plugins/rooms/rooms-api": 3}, result.frozen)

            pom(
                repository,
                "plugins/rooms/rooms-api",
                "io.brix.app:rooms",
                dependencies(
                    CONTRACT,
                    "jakarta.validation:jakarta.validation-api:provided",
                    "com.fasterxml.jackson.core:jackson-annotations",
                ),
            )
            write(
                api / FROZEN,
                "org.projectlombok:lombok provided\n"
                "jakarta.validation:jakarta.validation-api compile\n"
                "com.fasterxml.jackson.core:jackson-annotations compile optional\n"
                "io.swagger.core.v3:swagger-annotations compile\n"
                "org.projectlombok:lombok provided\n"
                "org.projectlombok:lombok\n"
                "org.junit.jupiter:junit-jupiter test\n",
            )
            where = f"plugins/rooms/rooms-api/{FROZEN}"
            malformed = (
                "is not '<groupId>:<artifactId> <scope>' with a scope other than test, optional after it for an "
                "optional dependency"
            )
            self.assertEqual(
                [
                    "plugins/rooms/beds-api (plugin-api): depends on org.projectlombok:lombok (provided), declared by "
                    "the parent pom plugins/rooms",
                    "plugins/rooms/rooms-api (plugin-api): depends on com.fasterxml.jackson.core:jackson-annotations "
                    "(compile), declared by its pom",
                    "plugins/rooms/rooms-api (plugin-api): depends on jakarta.validation:jakarta.validation-api "
                    "(provided), declared by its pom",
                    f"{where}:2: plugins/rooms/rooms-api no longer depends on "
                    "jakarta.validation:jakarta.validation-api (compile), so the line goes (exemption EX-2026-014)",
                    f"{where}:3: plugins/rooms/rooms-api no longer depends on "
                    "com.fasterxml.jackson.core:jackson-annotations (compile, optional), so the line goes (exemption "
                    "EX-2026-014)",
                    f"{where}:4: plugins/rooms/rooms-api no longer depends on io.swagger.core.v3:swagger-annotations "
                    "(compile), so the line goes (exemption EX-2026-014)",
                    f"{where}:5: lists org.projectlombok:lombok (provided) again",
                    f"{where}:6: 'org.projectlombok:lombok' {malformed}",
                    f"{where}:7: 'org.junit.jupiter:junit-jupiter test' {malformed}",
                ],
                GUARD.scan(repository).dependencies,
            )

    def test_an_api_or_core_module_registers_nothing_with_service_loader_or_spring_a_server_module_may(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/rooms/rooms-api")
            core = module(repository, "plugins/rooms/rooms-core")
            server = module(repository, "plugins/rooms/rooms-server")
            manifest(server, "rooms-api as plugin-api", "rooms-core as plugin-core", "rooms-server as plugin-server")
            auto_configuration = "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports"
            write(api / "src/main/resources" / PLUGIN, "fixture.RoomsPlugin\n")
            write(api / "src/test/resources" / PLUGIN, "fixture.TestPlugin\n")
            write(core / "src/main/resources" / auto_configuration, "fixture.RoomsConfiguration\n")
            write(
                core / "src/main/resources/META-INF/spring.factories",
                "org.springframework.context.ApplicationContextInitializer=fixture.RoomsInitializer\n",
            )
            write(core / "src/main/resources/META-INF/spring-configuration-metadata.json", "{}\n")
            write(server / "src/main/resources" / PLUGIN, "fixture.RoomsPlugin\n")
            write(server / "src/main/resources" / auto_configuration, "fixture.RoomsServerConfiguration\n")

            self.assertEqual(
                [
                    f"plugins/rooms/rooms-api (plugin-api): ships src/main/resources/{PLUGIN}",
                    "plugins/rooms/rooms-core (plugin-core): ships src/main/resources/META-INF/spring.factories",
                    f"plugins/rooms/rooms-core (plugin-core): ships src/main/resources/{auto_configuration}",
                ],
                GUARD.scan(repository).registrations,
            )

    def test_comments_and_strings_do_not_count(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/rooms/rooms-api")
            core = module(repository, "plugins/rooms/rooms-core")
            manifest(core, "rooms-api as plugin-api", "rooms-core as plugin-core")
            test(
                api,
                "@AnalyzeClasses(locations = ModuleClasses.class)\nclass ArchitectureTest {\n"
                "    // @ArchTest static final ArchTests API = BrixArchitectureRules.pluginApiProfile();\n"
                "    /* @ArchTest static final ArchTests OLD = BrixArchitectureRules.pluginApiProfile(); */\n"
                '    static final String WHY = "BrixArchitectureRules.pluginApiProfile()";\n}\n',
            )
            test(
                core,
                "/** Never {@code @Disabled} // nor {@code @ArchIgnore}. */\n"
                + guard_test("coreProfileV2").replace(
                    "{\n",
                    "{\n    static final String WHY = \"not @ArchIgnore'd, not // @Disabled\";\n    char c = '\"';\n",
                    1,
                ),
            )

            self.assertEqual([missing("plugins/rooms/rooms-api", "plugin-api")], GUARD.scan(repository).problems)

    def test_test_resources_build_output_hidden_directories_and_templates_hold_no_module(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            api = module(repository, "plugins/rooms/rooms-api")
            write(
                api / "src/test/resources/META-INF/brix/plugin-manifest.yaml", manifest_text("rooms-api as plugin-api")
            )
            main_class(
                module(repository, "plugins/rooms/rooms-api/src/test/resources/projects/fixture"),
                "io.brix.app.fixture.Fixture",
            )
            for elsewhere in (
                "plugins/rooms/rooms-api/target/generated",
                "ui/node_modules/some-package",
                ".worktrees/other/plugins/rooms-core",
            ):
                main_class(module(repository, elsewhere), "io.brix.app.rooms.Elsewhere")
            template = repository / "templates/plugin-core"
            main_class(template, "io.brix.app.template.Template")
            write(template / MANIFEST, manifest_text("template-core as plugin-core"))

            result = GUARD.scan(repository)
            self.assertEqual([], result.problems)
            self.assertEqual({}, result.kinds)

    def test_the_command_fails_with_each_problem_and_what_to_do(self) -> None:
        with TemporaryDirectory() as temporary:
            repository = Path(temporary)
            errors = io.StringIO()
            with contextlib.redirect_stderr(errors), contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(1, GUARD.main(["--repo-root", str(repository)]))
            self.assertIn("no plugin or operational module found", errors.getvalue())

            api = pom(
                repository,
                "plugins/rooms/rooms-api",
                None,
                dependencies(CONTRACT, "jakarta.validation:jakarta.validation-api"),
            )
            server = pom(repository, "plugins/rooms/rooms-server", None, "")
            manifest(server, "rooms-api as plugin-api", "rooms-server as plugin-server")
            test(server, guard_test("pluginProfile"))
            write(api / "src/main/resources" / PLUGIN, "fixture.RoomsPlugin\n")
            errors = io.StringIO()
            with contextlib.redirect_stderr(errors), contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(1, GUARD.main(["--repo-root", str(repository)]))
            self.assertIn(missing("plugins/rooms/rooms-api", "plugin-api"), errors.getvalue())
            self.assertIn("@AnalyzeClasses(locations = ModuleClasses.class)", errors.getvalue())
            self.assertIn(
                "plugins/rooms/rooms-api (plugin-api): depends on jakarta.validation:jakarta.validation-api "
                "(compile), declared by its pom",
                errors.getvalue(),
            )
            self.assertIn("Move the dependency to the core or server module, or to test scope.", errors.getvalue())
            self.assertIn(f"plugins/rooms/rooms-api (plugin-api): ships src/main/resources/{PLUGIN}", errors.getvalue())
            self.assertIn("Move the file to the server module:", errors.getvalue())

            test(api, guard_test("pluginApiProfile"))
            pom(
                repository,
                "plugins/rooms/rooms-api",
                None,
                dependencies(CONTRACT, "jakarta.validation:jakarta.validation-api:test"),
            )
            (api / "src/main/resources" / PLUGIN).unlink()
            output = io.StringIO()
            with contextlib.redirect_stdout(output):
                self.assertEqual(0, GUARD.main(["--repo-root", str(repository)]))
            self.assertIn(
                "2 module(s) run the profile of their moduleKind (plugin-api 1, plugin-server 1)", output.getvalue()
            )
            self.assertIn(
                f"Api dependencies: the 1 api module(s) declare nothing but {CONTRACT} outside test scope beyond the 0 "
                "dependencies that the lists of 0 of them freeze (exemption EX-2026-014).",
                output.getvalue(),
            )
            self.assertIn("Registrations: none of the 1 api and 0 core module(s) ships", output.getvalue())
            self.assertIn(
                "Test jars: none of the 2 module(s) declares a test jar outside test scope (D253).", output.getvalue()
            )

            pom(
                repository,
                "host/host-shell",
                None,
                "<dependencies><dependency><groupId>io.brix</groupId><artifactId>runtime-orchestrator</artifactId>"
                "<version>3.2.0</version><type>test-jar</type></dependency></dependencies>",
            )
            errors = io.StringIO()
            with contextlib.redirect_stderr(errors), contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(1, GUARD.main(["--repo-root", str(repository)]))
            self.assertIn(
                "host/host-shell: declares the test jar of io.brix:runtime-orchestrator in <dependencies> with no scope",
                errors.getvalue(),
            )
            self.assertIn("a test double that no host may run (standard-link plan D250, D253)", errors.getvalue())


if __name__ == "__main__":
    unittest.main()
