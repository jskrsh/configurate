# Configurate

![Build Status](https://img.shields.io/github/actions/workflow/status/jskrsh/configurate/build.yml?branch=trunk)
[![Apache 2.0 License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

A fork of [Configurate](https://github.com/SpongePowered/Configurate). See the [Configurate wiki](https://github.com/SpongePowered/Configurate/wiki) for more information.

Here is a small overview of some important changes:

- Support for more formats like TOML
- Many bug fixes and improvements some of them adapted from open pull requests in upstream
- Updated dependencies and third party libraries
- More Kotlin extensions, utilities and a lot of other small things

See the [changelog](CHANGELOG.md) for a full overview of all changes.

## Usage

#### Gradle

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.jskrsh.com/releases")
}

dependencies {
    implementation("com.jskrsh.configurate:configurate-yaml:4.7.3")
}
```

#### Maven

```xml
<repositories>
    <repository>
        <id>jskrsh</id>
        <url>https://repo.jskrsh.com/releases</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.jskrsh.configurate</groupId>
        <artifactId>configurate-yaml</artifactId>
        <version>4.7.3</version>
    </dependency>
</dependencies>
```

## License

Configurate is licensed under the [Apache License 2.0](LICENSE). Credit for the original project goes to [SpongePowered](https://github.com/SpongePowered) and its contributors.
