# Configurate

![Build Status](https://img.shields.io/github/actions/workflow/status/jskrsh/configurate/build.yml?branch=trunk)
[![Apache 2.0 License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

A fork of [Configurate](https://github.com/SpongePowered/Configurate), a simple node-based configuration library for Java applications that supports a wide variety of formats.

Main changes in this fork:

- Support for more formats such as TOML
- Many bug fixes and improvements some adapted from open upstream pull requests
- Updated dependencies and vendored libraries
- More Kotlin extensions and utilities

See the [changelog](CHANGELOG.md) for all changes.

## Usage

#### Gradle

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.jskrsh.com/releases")
}

dependencies {
    implementation("com.jskrsh.configurate:configurate-yaml:4.7.4")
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
        <version>4.7.4</version>
    </dependency>
</dependencies>
```

## License

Configurate is licensed under the [Apache License 2.0](LICENSE).