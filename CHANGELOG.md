# Changelog

## 4.7.3

- Added `ConfigurationNode#overwriteFrom` to merge another node into a node, with the values of the other node taking priority
- Properties: Files that aren't valid UTF-8 are now read as ISO-8859-1 instead of failing, and saved as UTF-8
- YAML: `yes`, `no`, `on` and `off` are booleans again when used as values without quotes, keys stay strings (breaking)
- Kotlin: Added `transform` to change nodes in a `ConfigurationTransformation` without moving them

## 4.7.2

- Added `replaceValues` to loaders, to change single values without rewriting the rest of a file (not for HOCON, XML and Jackson)
- Added `ConfigurateException#errors` to get all errors of a file at once, including those in lists and maps
- Fixed options of a loader builder being ignored if they are changed after the first `build`
- Fixed binary values being written as `[B@...` when converting to other formats, they are now saved as Base64
- Fixed comments before a closing brace in HOCON files getting lost
- Fixed comments after the root element in XML files getting lost
- YAML: Blank lines are now kept when saving
- CLI: Added `--key-separator` to split the keys of `.properties` files

## 4.7.1

- Added support for `.properties` files
- Comments at the end of a file are now kept when saving
- Added `ConfigurationNode#walk` to go through a node and everything below it
- Added `TransformAction#move` and `TransformAction#replaceDefault` for migrations
- Fixed mixed line endings on Windows in files with a header
- Kotlin: Added `loadAs`, `save` and `dataClasses` to load and save data classes directly
- Kotlin: Added `require`, `getList`, `setList`, `child` and `+=` for nodes
- Kotlin: Fixed `in` not finding nested paths

## 4.7.0

- Blank lines in HOCON files are now kept when saving
- `ConfigurationNode#require` now throws a `SerializationException` instead of a `NoSuchElementException` if there is no value (breaking)
- Fixed errors in transformations with wildcard paths being ignored
- Fixed some numbers being read as the wrong boolean with DataFixerUpper 7, such as `256` and `0.5`
- Fixed the existing file being destroyed when saving fails
- Fixed negative decimals losing their sign when read as an integer
- Fixed wrong elements being changed after removing an element from a list
- Fixed `null` in HOCON lists turning the list into a map
- Fixed files with a long comment at the top, a byte order mark, or without any content not loading
- Fixed `//` headers changing on every save
- Fixed hot reloading stopping after many file changes at once
- Fixed recursive types in the object mapper and recursive aliases in YAML causing a stack overflow
- Fixed moving a node into its own child in a transformation deleting it
- Fixed relative symbolic links when saving
- Fixed `0.0` and `0L` being read as `true`
- Fixed the line in parsing errors being wrong if the file has a header
- Fixed enums being saved with their class name or `toString`, as well as enums in lists and as map keys
- Enum values can now be written with dashes, and errors list the possible values
- Nodes now always store enums by name, so `raw` returns a string (breaking)
- Errors when serializing the values of a map are no longer ignored (breaking)
- Default values no longer replace existing values with the wrong type, such as with `getInt(5)` (breaking)
- Merging no longer replaces empty lists and strings, attributes, and representation hints (breaking)
- YAML: `yes`, `no`, `on`, `off`, dates, `12:30` and `010` are now strings, `getBoolean` still works (breaking)
- YAML: Block and flow style of maps and lists are now kept when saving
- YAML: Files are now indented with 2 spaces instead of 4 by default (breaking)
- YAML: Raised the limits for nested values and aliases
- HOCON: Comments followed by a blank line are now kept, as well as the order of merged objects
- HOCON: Syntax errors now have a message
- JSON: Numbers with an exponent and very large numbers can now be loaded
- JSON: Content after the end of the document is now an error (breaking)
- XML: Values like `007` and `1.10` are now strings, so they are no longer changed when saving (breaking)
- XML: Empty lists and maps, the order of lists, and keys that aren't valid tag names are now kept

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
