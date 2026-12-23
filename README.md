# Configurate

![Build Status](https://img.shields.io/github/actions/workflow/status/jskrsh/configurate/build.yml?branch=trunk)
[![Apache 2.0 License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

A fork of [Configurate](https://github.com/SpongePowered/Configurate) that mainly adds support for TOML and updates a few things.

## Usage

Replace `VERSION` with the latest [release](https://github.com/jskrsh/configurate/releases).

#### Gradle

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.jskrsh.com/releases")
}

dependencies {
    implementation("com.jskrsh.configurate:configurate-yaml:VERSION")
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
        <version>VERSION</version>
    </dependency>
</dependencies>
```

## License

Configurate is licensed under the [Apache License 2.0](LICENSE). Credit for the original project goes to [SpongePowered](https://github.com/SpongePowered) and its contributors.
