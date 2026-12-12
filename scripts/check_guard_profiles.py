#!/usr/bin/env python3
"""Check this repository's plugin and operational modules against their moduleKind (standard-link plan queue item 25).

A module's kind comes from metadata, never from its name (root BRX-RS-MANIFEST-009). The modules[] of a plugin's
src/main/resources/META-INF/brix/plugin-manifest.yaml name its plugin-api, plugin-core and plugin-server modules by
Maven coordinates (MANIFEST-001), and a module whose platform-operational.yaml says moduleKind: platform-operational is
an operational module (HOST-014). The old plugins that have no plugin-manifest.yaml yet are listed, each module with its
kind, in guard-profiles-legacy.txt beside this script (exemption EX-2026-015): the list only shrinks, as the mainline
moves those plugins to plugin-manifest.yaml. A manifest entry or a list line names a module of this repository, a
module has one kind, and a module with main classes under a plugin root (io.brix.app, io.brix.enterprise.app,
io.brix.samples) has a kind. The kinds shared-contract, ui-web and ui-mobile have no guard profile, so their entries
name no module here (D196, D198).

Each module has a test under src/test/java that imports its own classes with
@AnalyzeClasses(locations = ModuleClasses.class), is neither @Disabled nor @ArchIgnore'd and calls a profile of its
kind: pluginApiProfile() for plugin-api, pluginProfile() or coreProfileV2() for plugin-core, pluginProfile() for
plugin-server, operationalProfile() for platform-operational. No test of the module calls the profile of another kind;
commonsProfile() may come on top. The check reads the sources without comments, strings and character literals; the
tests themselves run in the build. Test resources, build output, hidden directories and templates hold no module (D197).

An api module (plugin-api) declares no dependency but io.brix:runtime-sdk-api outside test scope, in its pom or a
parent pom, their profiles included (MANIFEST-006): whatever it declares reaches every plugin that compiles against it.
A parent pom that is no module of this repository fails, as what it passes on cannot be read. What the old api modules
declared before the check is frozen, module by module, in
src/test/resources/META-INF/brix/guard/api-non-contract-dependencies.txt (exemption EX-2026-014), one
'<groupId>:<artifactId> <scope>' a line, optional after it for an optional dependency. A dependency its module's list
does not name fails, and a changed scope or optional flag makes a new dependency; a line whose dependency the poms no
longer declare fails too, so a list only shrinks. An api or core module (plugin-api, plugin-core) ships no ServiceLoader
registration (META-INF/services) and no Spring auto-configuration or factories (META-INF/spring.factories,
META-INF/spring) in src/main/resources (MANIFEST-006, MANIFEST-007, MANIFEST-011): the plugin's server module publishes
its one provider (D202).

Every module of this repository declares a test jar (<type>test-jar</type> or <classifier>tests</classifier>) with
<scope>test</scope> itself, in <dependencies> and <dependencyManagement>, its profiles' included (standard-link plan
D250, D253): a test jar holds test code, such as the in-process transport of runtime-orchestrator's, a test double that
no host may run, so it never reaches a module's jar or a host's.

brix runs the same checks, without the lists, as RepositoryGuardProfilesTest (D200), all but the test jars'.
"""

from __future__ import annotations

import argparse
import os
import re
import sys
import xml.etree.ElementTree as ElementTree
from dataclasses import dataclass, field
from pathlib import Path
from typing import NamedTuple

import yaml


MANIFEST = "src/main/resources/META-INF/brix/plugin-manifest.yaml"
DESCRIPTOR = "src/main/resources/META-INF/brix/platform-operational.yaml"
LEGACY = "scripts/guard-profiles-legacy.txt"
FROZEN = "src/test/resources/META-INF/brix/guard/api-non-contract-dependencies.txt"
OPERATIONAL = "platform-operational"

# The profiles a module of each kind may run, at least one of them (D197).
PROFILES = {
    "plugin-api": ("pluginApiProfile",),
    "plugin-core": ("pluginProfile", "coreProfileV2"),
    "plugin-server": ("pluginProfile",),
    OPERATIONAL: ("operationalProfile",),
}
PLUGIN_KINDS = ("plugin-api", "plugin-core", "plugin-server")
PLUGIN_ROOTS = ("io.brix.app", "io.brix.enterprise.app", "io.brix.samples")

# The only dependency an api module declares outside test scope (D202).
CONTRACT = "io.brix:runtime-sdk-api"
# Where a module registers with ServiceLoader or Spring, under src/main/resources (D202).
REGISTRATIONS = ("META-INF/services", "META-INF/spring.factories", "META-INF/spring")

# Build output, packages and a module's own sources hold no module; hidden directories neither.
NOT_MODULES = frozenset({"target", "node_modules", "src"})

ANALYZE_CLASSES = re.compile(r"@(?:[\w.]+\.)?AnalyzeClasses\s*\(([^)]*)\)")
# The module's own classes and nothing else: no packages, no other locations.
MODULE_CLASSES = re.compile(
    r"\s*locations\s*=\s*\{?\s*(?:io\.brix\.architecture\.guard\.)?ModuleClasses\.class\s*\}?\s*"
)
DISABLED = re.compile(r"@(?:[\w.]+\.)?(?:Disabled|ArchIgnore)\b")
PACKAGE = re.compile(r"\bpackage\s+([\w.]+)\s*;")
LEGACY_LINE = re.compile(r"([\w.-]+:[\w.-]+)\s+([\w-]+)")
FROZEN_LINE = re.compile(r"([\w.-]+:[\w.-]+)\s+(compile|provided|runtime|system)(?:\s+(optional))?")

PROFILE_GUIDANCE = (
    "Every plugin and operational module runs the guard profile of its moduleKind, which its plugin's "
    "plugin-manifest.yaml or its platform-operational.yaml names (standard-link plan queue item 25, D196, "
    f"D197); the old plugins' modules are in {LEGACY} (exemption EX-2026-015), a new module is not. Give "
    "each module a test under src/test/java like\n\n"
    "    @AnalyzeClasses(locations = ModuleClasses.class)\n"
    "    class ArchitectureTest {\n\n"
    "        @ArchTest\n"
    "        static final ArchTests PROFILE = BrixArchitectureRules.pluginProfile();\n"
    "    }\n\n"
    "with pluginApiProfile() for plugin-api, pluginProfile() or coreProfileV2() for plugin-core, "
    "pluginProfile() for plugin-server and operationalProfile() for platform-operational (see the Testing "
    "guide of brix):"
)
DEPENDENCY_GUIDANCE = (
    f"An api module (moduleKind plugin-api) declares no dependency but {CONTRACT} outside test scope, in its pom "
    "or a parent pom (root BRX-RS-MANIFEST-006, standard-link plan queue item 25, D202): whatever it declares reaches "
    "every plugin that compiles against it. Move the dependency to the core or server module, or to test scope. What "
    f"the old api modules declared before the check is frozen, module by module, in {FROZEN} (exemption "
    "EX-2026-014): a list only shrinks, and its line goes with the dependency:"
)
TEST_JAR_GUIDANCE = (
    "A test jar (<type>test-jar</type> or <classifier>tests</classifier>) holds test code, such as runtime-orchestrator's "
    "in-process transport, a test double that no host may run (standard-link plan D250, D253). Declare it with "
    "<scope>test</scope> itself, in <dependencies> and <dependencyManagement> alike, so it never reaches a module's "
    "jar or a host's:"
)
REGISTRATION_GUIDANCE = (
    "An api or core module ships no ServiceLoader registration (META-INF/services) and no Spring auto-configuration "
    "or factories (META-INF/spring.factories, META-INF/spring) in src/main/resources (root BRX-RS-MANIFEST-006, "
    "MANIFEST-007, MANIFEST-011, standard-link plan queue item 25, D202): the plugin's server module publishes its "
    "one provider. Move the file to the server module:"
)


class Dependency(NamedTuple):
    """A dependency that a pom declares outside test scope."""

    coordinates: str
    scope: str
    optional: bool

    def __str__(self) -> str:
        return f"{self.coordinates} ({self.scope}{', optional' if self.optional else ''})"


@dataclass
class Module:
    """A Maven module: its groupId:artifactId, its parent's (or None), what it declares outside test scope and each
    test jar it declares without test scope."""

    coordinates: str
    parent: str | None
    dependencies: list[Dependency]
    test_jars: list[str] = field(default_factory=list)


@dataclass
class Scan:
    """What the check found: each named module's kind by path, the paths the legacy list names, the number of
    dependencies each api module's list freezes, and what is wrong with the guard profiles, with the api modules'
    dependencies, with the api and core modules' registrations and with the test jars, and how many modules the
    test jars' check read."""

    kinds: dict[str, str] = field(default_factory=dict)
    legacy: set[str] = field(default_factory=set)
    frozen: dict[str, int] = field(default_factory=dict)
    problems: list[str] = field(default_factory=list)
    dependencies: list[str] = field(default_factory=list)
    registrations: list[str] = field(default_factory=list)
    test_jars: list[str] = field(default_factory=list)
    modules: int = 0


def scan(repository: Path) -> Scan:
    """Name each module's kind from the metadata and check that each named module runs the profile of its kind, that
    each api module depends only on the contract, that no api or core module registers with ServiceLoader or
    Spring and that every module declares each test jar in test scope."""

    modules = maven_modules(repository)
    by_coordinates: dict[str, list[str]] = {}
    for path, module in modules.items():
        by_coordinates.setdefault(module.coordinates, []).append(path)
    result = Scan()
    named: dict[str, dict[str, str]] = {}  # module -> kind -> the file that names it

    for path in modules:
        manifest = repository / path / MANIFEST
        if manifest.is_file():
            source = relative(repository, manifest)
            entries = load_yaml(manifest).get("modules")
            if not isinstance(entries, list):
                result.problems.append(f"{source}: no modules[] list")
                continue
            for entry in entries:
                fields = entry if isinstance(entry, dict) else {}
                kind = fields.get("moduleKind")
                if kind not in PLUGIN_KINDS:
                    continue  # shared-contract, ui-web and ui-mobile have no guard profile
                coordinates = f"{fields.get('groupId')}:{fields.get('artifactId')}"
                found = by_coordinates.get(coordinates, [])
                if not found:
                    result.problems.append(f"{source}: {no_module(coordinates, kind)}")
                for module in found:
                    named.setdefault(module, {})[kind] = source
        descriptor = repository / path / DESCRIPTOR
        if descriptor.is_file():
            kind = load_yaml(descriptor).get("moduleKind")
            if kind == OPERATIONAL:
                named.setdefault(path, {})[OPERATIONAL] = relative(repository, descriptor)
            else:
                result.problems.append(
                    f"{relative(repository, descriptor)}: moduleKind is {kind}, not {OPERATIONAL} (HOST-014)"
                )

    for module, kind in legacy_entries(repository, by_coordinates, result.problems):
        if module in named:
            sources = " and ".join(sorted(set(named[module].values())))
            result.problems.append(
                f"{module}: {sources} names it, so its line in {LEGACY} goes (exemption EX-2026-015)"
            )
            continue
        result.legacy.add(module)
        named.setdefault(module, {})[kind] = LEGACY

    for module, sources in named.items():
        if len(sources) == 1:
            result.kinds[module] = next(iter(sources))
        else:
            result.problems.append(
                f"{module}: named with two moduleKinds, "
                + " and ".join(f"{kind} by {source}" for kind, source in sorted(sources.items()))
            )
    for module in modules:
        if module not in named:
            plugin_package = next((name for name in packages(repository / module) if under_a_plugin_root(name)), None)
            if plugin_package is not None:
                result.problems.append(unlisted(module, plugin_package))
    for module, kind in result.kinds.items():
        result.problems.extend(profile_problems(module, repository / module, kind))
        if kind == "plugin-api":
            problems, frozen = dependency_problems(repository, module, modules, by_coordinates)
            result.dependencies.extend(problems)
            if frozen:
                result.frozen[module] = frozen
        if kind in ("plugin-api", "plugin-core"):
            result.registrations.extend(registration_problems(module, repository / module, kind))
    for path, module in modules.items():
        result.test_jars.extend(f"{path}: {declared}" for declared in module.test_jars)
    result.modules = len(modules)
    result.kinds = dict(sorted(result.kinds.items()))
    result.problems.sort()
    result.dependencies.sort()
    result.registrations.sort()
    result.test_jars.sort()
    return result


def legacy_entries(
    repository: Path, by_coordinates: dict[str, list[str]], problems: list[str]
) -> list[tuple[str, str]]:
    """Return the module and kind of each line of the legacy list, adding a problem for each line that is wrong."""

    path = repository / LEGACY
    if not path.is_file():
        return []
    entries: list[tuple[str, str]] = []
    seen: set[str] = set()
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        text = line.split("#", 1)[0].strip()
        if not text:
            continue
        where = f"{LEGACY}:{number}"
        match = LEGACY_LINE.fullmatch(text)
        if match is None:
            problems.append(f"{where}: '{text}' is not '<groupId>:<artifactId> <moduleKind>'")
            continue
        coordinates, kind = match.groups()
        if kind not in PLUGIN_KINDS:
            problems.append(f"{where}: {coordinates} as {kind}, which is not plugin-api, plugin-core or plugin-server")
            continue
        if coordinates in seen:
            problems.append(f"{where}: lists {coordinates} again")
            continue
        seen.add(coordinates)
        found = by_coordinates.get(coordinates, [])
        if not found:
            problems.append(f"{where}: {no_module(coordinates, kind)}")
        entries.extend((module, kind) for module in found)
    return entries


def profile_problems(path: str, module: Path, kind: str) -> list[str]:
    """Return what is wrong with the tests of a module of the given kind."""

    own = PROFILES[kind]
    others = sorted({profile for profiles in PROFILES.values() for profile in profiles} - set(own))
    problems = []
    runs = False
    for test in java_files(module / "src" / "test" / "java"):
        code = without_comments(test.read_text(encoding="utf-8"))
        runs |= (
            imports_module_classes(code)
            and DISABLED.search(code) is None
            and any(calls(code, profile) for profile in own)
        )
        for other in others:
            if calls(code, other):
                problems.append(
                    f"{path} ({kind}): {relative(module, test)} calls {other}(), the profile of another moduleKind"
                )
    if not runs:
        problems.append(missing(path, kind))
    return problems


def dependency_problems(
    repository: Path, path: str, modules: dict[str, Module], by_coordinates: dict[str, list[str]]
) -> tuple[list[str], int]:
    """Return what an api module's pom and its parent poms declare outside test scope beyond the contract and its
    list does not freeze, each line of the list that is wrong or names nothing the poms declare, and the number of
    dependencies the list freezes (D202, exemption EX-2026-014)."""

    found, problems = declarations(path, modules, by_coordinates)
    frozen = frozen_dependencies(repository, path, problems)
    for dependency, declarer in found:
        if dependency not in frozen:
            problems.append(f"{path} (plugin-api): depends on {dependency}, declared by {declarer}")
    declared = {dependency for dependency, _ in found}
    for dependency, where in frozen.items():
        if dependency not in declared:
            problems.append(
                f"{where}: {path} no longer depends on {dependency}, so the line goes (exemption EX-2026-014)"
            )
    return problems, len(frozen)


def declarations(
    path: str, modules: dict[str, Module], by_coordinates: dict[str, list[str]]
) -> tuple[list[tuple[Dependency, str]], list[str]]:
    """Return what an api module's pom and its parent poms declare outside test scope beyond the contract, each with
    the pom that declares it, and the problem of a parent pom that is no module of this repository."""

    found: list[tuple[Dependency, str]] = []
    problems: list[str] = []
    seen: set[str] = set()
    declarer: str | None = path
    while declarer is not None and declarer not in seen:
        seen.add(declarer)
        pom = modules[declarer]
        by = "its pom" if declarer == path else f"the parent pom {declarer}"
        found.extend((dependency, by) for dependency in pom.dependencies if dependency.coordinates != CONTRACT)
        declarer = None
        if pom.parent is not None:
            parents = by_coordinates.get(pom.parent, [])
            if parents:
                declarer = parents[0]
            else:
                problems.append(
                    f"{path} (plugin-api): inherits from {pom.parent}, which is no module of this repository, so "
                    "what it inherits cannot be checked"
                )
    return found, problems


def frozen_dependencies(repository: Path, path: str, problems: list[str]) -> dict[Dependency, str]:
    """Return each dependency that the api module's list freezes with the line that names it, adding a problem for
    each line that is wrong."""

    file = repository / path / FROZEN
    if not file.is_file():
        return {}
    source = relative(repository, file)
    frozen: dict[Dependency, str] = {}
    for number, line in enumerate(file.read_text(encoding="utf-8").splitlines(), start=1):
        text = line.split("#", 1)[0].strip()
        if not text:
            continue
        where = f"{source}:{number}"
        match = FROZEN_LINE.fullmatch(text)
        if match is None:
            problems.append(
                f"{where}: '{text}' is not '<groupId>:<artifactId> <scope>' with a scope other than test, optional "
                "after it for an optional dependency"
            )
            continue
        dependency = Dependency(match.group(1), match.group(2), match.group(3) is not None)
        if dependency in frozen:
            problems.append(f"{where}: lists {dependency} again")
            continue
        frozen[dependency] = where
    return frozen


def registration_problems(path: str, module: Path, kind: str) -> list[str]:
    """Return the ServiceLoader registrations and Spring auto-configuration or factories an api or core module
    ships."""

    resources = module / "src" / "main" / "resources"
    problems = []
    for registration in REGISTRATIONS:
        place = resources / registration
        for file in [place] if place.is_file() else files(place):
            problems.append(f"{path} ({kind}): ships {relative(module, file)}")
    return problems


def no_module(coordinates: str, kind: str) -> str:
    """The problem of a manifest entry or list line that names no module."""

    return f"lists {coordinates} as {kind}, but no module of this repository has these coordinates"


def missing(path: str, kind: str) -> str:
    """The problem of a module without a test that runs the profile of its kind."""

    profiles = " or ".join(f"{profile}()" for profile in PROFILES[kind])
    return (
        f"{path} ({kind}): no test under src/test/java imports with @AnalyzeClasses(locations = ModuleClasses.class), "
        f"calls {profiles} and is neither @Disabled nor @ArchIgnore'd"
    )


def unlisted(path: str, plugin_package: str) -> str:
    """The problem of a module with main classes under a plugin root and no kind."""

    return (
        f"{path}: main classes in {plugin_package}, under a plugin root, but no plugin-manifest.yaml lists the module "
        f"as plugin-api, plugin-core or plugin-server, it has no platform-operational.yaml and it is no old plugin "
        f"module of {LEGACY}"
    )


def imports_module_classes(code: str) -> bool:
    """Tell whether the code imports with exactly @AnalyzeClasses(locations = ModuleClasses.class)."""

    return any(MODULE_CLASSES.fullmatch(arguments.group(1)) for arguments in ANALYZE_CLASSES.finditer(code))


def calls(code: str, profile: str) -> bool:
    """Tell whether the code calls the profile."""

    return re.search(rf"\b{profile}\s*\(\s*\)", code) is not None


def under_a_plugin_root(package: str) -> bool:
    """Tell whether the package is a plugin root or lies under one."""

    return any(package == root or package.startswith(root + ".") for root in PLUGIN_ROOTS)


def packages(module: Path) -> list[str]:
    """Return the packages of the module's main sources, sorted."""

    found = set()
    for source in java_files(module / "src" / "main" / "java"):
        declaration = PACKAGE.search(without_comments(source.read_text(encoding="utf-8")))
        if declaration is not None:
            found.add(declaration.group(1))
    return sorted(found)


def without_comments(source: str) -> str:
    """Return the source with every comment replaced by a space and every string, text block and character literal
    emptied, so that neither a commented-out annotation or call nor one quoted in a string counts."""

    code = []
    at = 0
    while at < len(source):
        c = source[at]
        if source.startswith('"""', at):
            end = source.find('"""', at + 3)
            at = len(source) if end < 0 else end + 3
            code.append('""')
        elif c in "\"'":
            end = at + 1
            while end < len(source) and source[end] != c and source[end] != "\n":
                end += 2 if source[end] == "\\" else 1
            at = min(end + 1, len(source))
            code.append(c + c)
        elif source.startswith("//", at):
            end = source.find("\n", at)
            at = len(source) if end < 0 else end
            code.append(" ")
        elif source.startswith("/*", at):
            end = source.find("*/", at + 2)
            at = len(source) if end < 0 else end + 2
            code.append(" ")
        else:
            code.append(c)
            at += 1
    return "".join(code)


def maven_modules(repository: Path) -> dict[str, Module]:
    """Return every Maven module under the repository, by path."""

    modules = {}
    for directory, subdirectories, files in os.walk(repository):
        subdirectories[:] = sorted(
            name for name in subdirectories if not name.startswith(".") and name not in NOT_MODULES
        )
        if "pom.xml" in files:
            modules[relative(repository, Path(directory))] = read_module(Path(directory) / "pom.xml")
    return dict(sorted(modules.items()))


def read_module(pom: Path) -> Module:
    """Return the pom's groupId:artifactId, the group inherited from the parent when the pom names none, its parent's
    groupId:artifactId, the dependencies it declares outside test scope and the test jars it declares without test
    scope, its profiles' included."""

    project = ElementTree.parse(pom).getroot()
    parent = child(project, "parent")
    group = text(project, "groupId") or (text(parent, "groupId") if parent is not None else None)
    dependencies = non_test_dependencies(child(project, "dependencies"))
    test_jars = test_jars_outside_test_scope(project, "")
    for profile in children(child(project, "profiles"), "profile"):
        dependencies.extend(non_test_dependencies(child(profile, "dependencies")))
        test_jars.extend(test_jars_outside_test_scope(profile, f" of the profile {text(profile, 'id')}"))
    return Module(
        f"{group}:{text(project, 'artifactId')}",
        None if parent is None else f"{text(parent, 'groupId')}:{text(parent, 'artifactId')}",
        dependencies,
        test_jars,
    )


def test_jars_outside_test_scope(container: ElementTree.Element, where: str) -> list[str]:
    """Return each test jar that the <dependencies> and <dependencyManagement> of a project or profile declare
    without <scope>test</scope> (D253)."""

    found = []
    for section, dependencies in (
        ("dependencies", child(container, "dependencies")),
        ("dependencyManagement", child(child(container, "dependencyManagement"), "dependencies")),
    ):
        for dependency in children(dependencies, "dependency"):
            if text(dependency, "type") != "test-jar" and text(dependency, "classifier") != "tests":
                continue
            scope = text(dependency, "scope")
            if scope != "test":
                found.append(
                    f"declares the test jar of {text(dependency, 'groupId')}:{text(dependency, 'artifactId')} in "
                    f"<{section}>{where} with {'no scope' if scope is None else f'scope {scope}'}"
                )
    return found


def non_test_dependencies(dependencies: ElementTree.Element | None) -> list[Dependency]:
    """Return the dependencies of a <dependencies> element outside test scope."""

    found = []
    for dependency in children(dependencies, "dependency"):
        scope = text(dependency, "scope") or "compile"
        if scope != "test":
            found.append(
                Dependency(
                    f"{text(dependency, 'groupId')}:{text(dependency, 'artifactId')}",
                    scope,
                    text(dependency, "optional") == "true",
                )
            )
    return found


def children(element: ElementTree.Element | None, name: str) -> list[ElementTree.Element]:
    """Return the element's children of the given name, whatever their namespace."""

    if element is None:
        return []
    return [node for node in element if node.tag.rsplit("}", 1)[-1] == name]


def child(element: ElementTree.Element | None, name: str) -> ElementTree.Element | None:
    """Return the element's first child of the given name, whatever its namespace."""

    found = children(element, name)
    return found[0] if found else None


def text(element: ElementTree.Element | None, name: str) -> str | None:
    """Return the trimmed text of the element's child of the given name."""

    node = child(element, name)
    return None if node is None or node.text is None else node.text.strip()


def load_yaml(path: Path) -> dict:
    """Return the YAML document of the file, or an empty mapping when it is no mapping."""

    document = yaml.safe_load(path.read_text(encoding="utf-8"))
    return document if isinstance(document, dict) else {}


def java_files(root: Path) -> list[Path]:
    """Return the Java files under the directory, sorted."""

    return sorted(path for path in root.rglob("*.java") if path.is_file()) if root.is_dir() else []


def files(root: Path) -> list[Path]:
    """Return the files under the directory, sorted."""

    return sorted(path for path in root.rglob("*") if path.is_file()) if root.is_dir() else []


def relative(base: Path, path: Path) -> str:
    """Return the path relative to the base, with forward slashes."""

    return path.relative_to(base).as_posix() if path != base else "."


def parse_args(argv: list[str]) -> argparse.Namespace:
    """Parse command-line arguments."""

    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument(
        "--repo-root",
        type=Path,
        default=Path(__file__).resolve().parent.parent,
        help="repository to check (default: the one holding this script)",
    )
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    """Run the check and return the process exit code."""

    repository = parse_args(argv).repo_root.resolve()
    result = scan(repository)
    if not result.kinds and not result.problems:
        print(f"Guard profiles: no plugin or operational module found under {repository}", file=sys.stderr)
        return 1
    failures = [
        guidance + "\n  " + "\n  ".join(problems)
        for guidance, problems in (
            (PROFILE_GUIDANCE, result.problems),
            (DEPENDENCY_GUIDANCE, result.dependencies),
            (REGISTRATION_GUIDANCE, result.registrations),
            (TEST_JAR_GUIDANCE, result.test_jars),
        )
        if problems
    ]
    if failures:
        print("\n\n".join(failures), file=sys.stderr)
        return 1
    counts = ", ".join(
        f"{kind} {sum(1 for found in result.kinds.values() if found == kind)}"
        for kind in PROFILES
        if kind in result.kinds.values()
    )
    apis = sum(1 for kind in result.kinds.values() if kind == "plugin-api")
    cores = sum(1 for kind in result.kinds.values() if kind == "plugin-core")
    print(
        f"Guard profiles: {len(result.kinds)} module(s) run the profile of their moduleKind ({counts}); "
        f"{len(result.legacy)} of them are old plugin modules of {LEGACY} (exemption EX-2026-015)."
    )
    print(
        f"Api dependencies: the {apis} api module(s) declare nothing but {CONTRACT} outside test scope beyond the "
        f"{sum(result.frozen.values())} dependencies that the lists of {len(result.frozen)} of them freeze "
        "(exemption EX-2026-014)."
    )
    print(
        f"Registrations: none of the {apis} api and {cores} core module(s) ships a ServiceLoader registration or "
        "Spring auto-configuration or factories."
    )
    print(
        f"Test jars: none of the {result.modules} module(s) declares a test jar outside test scope (D253)."
    )
    for module, kind in result.kinds.items():
        notes = [kind]
        if module in result.legacy:
            notes.append("legacy list")
        if module in result.frozen:
            count = result.frozen[module]
            notes.append(f"{count} frozen {'dependency' if count == 1 else 'dependencies'}")
        print(f"  {module} ({', '.join(notes)})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
