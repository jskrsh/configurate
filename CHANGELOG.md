# Changelog

## 4.6.1

- Blank lines in HOCON files are now kept when saving
- `ConfigurationNode#require` now throws a `SerializationException` instead of a `NoSuchElementException` if there is no value (breaking)
- Fixed errors in transformations with wildcard paths being ignored
- Fixed some numbers being read as the wrong boolean with DataFixerUpper 7, such as `256` and `0.5`
- Javadoc jars are no longer published, the documentation is still included in the sources jars

## 4.6.0

- Comments in YAML files are now kept when saving
- Quotes and multi-line strings in YAML files are now kept when saving
- Long strings in YAML files are no longer wrapped when saving
- YAML syntax errors now show the line and column
- Added Java module declarations (JPMS)
- Updated Guice to 7, which uses `jakarta.inject` instead of `javax.inject` (breaking)
- Updated the bundled SnakeYAML to 2.7 and Typesafe Config to 1.4.10
- Fixed the CLI tool crashing when started with `gradle run`
- Building the project now requires Java 25, using it still requires Java 21

## 4.5.0

First release of this fork, based on Configurate 4.2.0.

- Added support for TOML
- Added support for DataFixerUpper 7
- Java 21 is now required (breaking)
- Changed the group id to `com.jskrsh.configurate` (breaking)
- Switched nullness annotations to JSpecify (breaking)
- Fixed a memory leak in the YAML loader
- Fixed parsing errors not marking the last character of a line
- Updated dependencies
