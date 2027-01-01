# Formatic

[![Java 21+](https://img.shields.io/badge/Java-21%2B-blue)](https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.marccollin/formatic-core)](https://central.sonatype.com/artifact/io.github.marccollin/formatic-core)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

**Generate responsive HTML forms and JSON Schemas from Java annotations—rendered with Thymeleaf, JTE, or Pebble, with or without Spring Boot, in your choice of CSS framework.**

![Example Formatic form](formatic_thymeleaf_horizontal_bulma.jpg)

## ✨ Features

- Generate form fields from annotations on Java DTOs, including nested DTOs (`@NestedForm`).
- Support text, date/time, range, color, choice, checkbox, file, and other common input types.
- Fill choices with static values or dynamic option providers, and link selects in a master-detail relationship with `dependsOn` (province → city).
- Group related fields in a `<fieldset>` with a legend (`group` attribute and `@Form(groups = @FieldGroup(...))`).
- Set a per-form submit button label with `@Form(submitLabel = ...)`, plain text or a `#{key}` message.
- Add help text under a field with `helpText`, linked to it with `aria-describedby`.
- Customize server-side validation messages per rule (`requiredMessage`, `lengthMessage`, …) or per field (`errorMessage`), as plain text or `#{key}` messages.
- Show or hide fields with `displayCondition` (for example `displayCondition = "paymentMethod=visa"`); hidden fields are neither submitted nor validated, and `FormaticHiddenValues.clear(form)` drops a value a client sends for one anyway.
- Render HTML with your choice of template engine:
  - **Thymeleaf**: Spring Boot starter for Spring MVC, or a standalone renderer without Spring.
  - **JTE**: precompiled templates, usable standalone or as Spring MVC views.
  - **Pebble**: usable standalone or as Spring MVC views.
- Choose bundled Bootstrap, Tailwind CSS, or Bulma templates, in vertical or horizontal layouts.
- Export forms as **JSON Schema** (Draft 2020-12) and as a combined JSON Schema and **RJSF** UI schema for JavaScript front ends.
- Validate submissions on the server with the same annotations through Jakarta Validation (`@FormaticValidated`).
- Customize field metadata, labels (i18n), and override the bundled templates.

## 🚀 Quick Start

Formatic requires Java 21 or higher. Clone the repository and start the example app:

```bash
git clone https://github.com/marccollin/formatic.git
cd formatic
./gradlew :formatic-example:bootRun
```

Open the example form:

```text
http://localhost:8080/form?class=com.formatic.example.dto.Editor&cssLibrary=BOOTSTRAP
```

The [Running the Example](#-running-the-example) section has more sample URLs.

To try Formatic-derived server validation, open
[`http://localhost:8080/validated-contact`](http://localhost:8080/validated-contact).
The same DTO is also accepted as JSON at `POST /api/validated-contact`; see
the [validation example](docs/USER_GUIDE.md#runnable-validation-example).

The same form also runs in the browser with React JSON Schema Form (RJSF) at
[`http://localhost:8080/rjsf-contact.html`](http://localhost:8080/rjsf-contact.html):
the page reads its schema from `GET /api/forms/validated-contact/rjsf` and posts
JSON to `POST /api/validated-contact`. React and RJSF are loaded from a CDN, so
the page needs an Internet connection.

## 📦 Installation

Formatic is published on [Maven Central](https://central.sonatype.com/search?q=io.github.marccollin) under the group ID `io.github.marccollin`. No extra repository is needed beyond `mavenCentral()`.

**Gradle** (Spring Boot with Thymeleaf):

```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation 'io.github.marccollin:formatic-spring-boot-starter-thymeleaf:0.5.0'
}
```

**Maven:**

```xml
<dependency>
    <groupId>io.github.marccollin</groupId>
    <artifactId>formatic-spring-boot-starter-thymeleaf</artifactId>
    <version>0.5.0</version>
</dependency>
```

Other modules (for example `formatic-render-jte`, `formatic-render-pebble`, `formatic-schema-json`, or `formatic-validation-jakarta`) use the same group ID and version; see the module table below.

> Formatic is at `0.5.0`, so the API may still change before `1.0.0`. Java package names remain `com.formatic.*`.

To work on Formatic itself, applications in this repository's multi-project build can depend on a project module:

```groovy
dependencies {
    implementation project(':formatic-spring-boot-starter-thymeleaf')
}
```

### Modules and dependency relationships

| Module | Purpose | Dependency behavior |
|---|---|---|
| `formatic-core` | Annotations, metadata, and field builders; independent of Spring and Thymeleaf | Brings Byte Buddy as a transitive runtime dependency, used in the default `BYTECODE` mode to generate the accessors that read and write form fields; `formatic.mode` selects `REFLECTION`, `BYTECODE`, or `COMPILED` ([modes](docs/USER_GUIDE.md#modes)). Logs through the JDK's `System.Logger`, so no logging library is required; Spring Boot routes these messages to its own logging. The annotation processor's JavaPoet dependency is processor-only. |
| `formatic-spring` | Spring Boot auto-configuration for metadata builders and option providers | Exposes `formatic-core` as an API dependency and uses the Spring Boot Web and Validation starters. Does not select a rendering engine. |
| `formatic-render-thymeleaf` | Plain Java Thymeleaf renderer for Bootstrap, Tailwind CSS, and Bulma | Uses the rendering API and Thymeleaf, without Spring. |
| `formatic-spring-boot-starter-thymeleaf` | Spring Boot integration and Spring MVC Thymeleaf templates for Bootstrap, Tailwind CSS, and Bulma | Exposes `formatic-spring` and the standalone Thymeleaf renderer; adds the Spring Boot Thymeleaf starter. |
| `formatic-render-api` | Plain Java HTML rendering contract | Exposes `formatic-core` metadata; does not depend on Spring or a template engine. |
| `formatic-render-jte` | Precompiled JTE renderer for Bootstrap, Tailwind CSS, and Bulma (vertical and horizontal) | Uses the rendering API and does not require Spring. |
| `formatic-render-pebble` | Pebble renderer for Bootstrap, Tailwind CSS, and Bulma (vertical and horizontal) | Uses the rendering API and brings in Pebble, without Spring. |
| `formatic-schema-json` | Strict JSON Schema Draft 2020-12 export from form metadata | Exposes core and Jackson; uses NetworkNT to validate defaults and choices. Does not depend on Spring or an HTML engine. |
| `formatic-schema-rjsf` | Combined JSON Schema and RJSF UI schema | Exposes the JSON Schema module; maps widgets and presentation without Spring or HTML engines. |
| `formatic-validation-jakarta` | Opt-in server-side validation of Formatic constraints through `@FormaticValidated` | Exposes core and Jakarta Validation API; applications supply a validation provider. Supports required, text/phone lengths, a portable HTML pattern subset, numeric and local date/time bounds/steps, typed static choices, and email/absolute-URI/hex-color syntax. |
| `formatic-example` | Demo application and usage examples | Not required by applications using Formatic. |

With Gradle's published module metadata, `formatic-spring`'s implementation dependencies are available at runtime, but are not part of its compile-time API. Use Spring Boot's dependency management (for example, its Gradle plugin or BOM) to align Spring dependency versions. The configuration processor is a build-time annotation processor, not a runtime integration requirement.

For JSON Schema export and its supported subset, see the
[JSON support guide](docs/JSON_SUPPORT.md#using-the-json-schema-exporter).
The running example exposes the customer definition at
`GET /api/forms/customer`, returning framework-neutral `{schema, ui}` with localized field
labels. For an RJSF frontend demo, see `http://localhost:8080/rjsf-contact.html` above.

For server-side checks from the same annotations, see
[`@FormaticValidated`](docs/USER_GUIDE.md#server-side-validation-with-formaticvalidated).

To test unreleased changes from a local checkout in a separate Gradle project, add it as a composite build in `settings.gradle` (adjust the path as needed). It substitutes the published coordinates with your local modules:

```groovy
includeBuild('../formatic')
```

### Starting a Spring Boot application

Add `formatic-spring-boot-starter-thymeleaf` as a dependency, annotate a DTO, and create your own
Spring MVC controller that builds field metadata and returns a bundled Thymeleaf
view such as `bootstrap/forms/vertical/form-base`. The library supplies
auto-configuration and templates; it does not supply a generic `/form` endpoint
or a form-submission controller. The
[new-project walkthrough](docs/USER_GUIDE.md#starting-a-new-spring-boot-project)
covers a complete GET/POST example, template selection and overrides, and
localization.

If you previously used `formatic-render-thymeleaf` for Spring MVC templates, replace it with `formatic-spring-boot-starter-thymeleaf`.
Existing Thymeleaf view names, fragment signatures, and template override paths are unchanged.

For alternative engines, see the [JTE](docs/USER_GUIDE.md#rendering-with-jte) and
[Pebble](docs/USER_GUIDE.md#rendering-with-pebble) walkthroughs. Try the same
customer form at `/jte/customer` and `/pebble/customer` in the example app.

## 📖 Basic Usage

Annotate fields in a DTO to describe the form:

```java
import com.formatic.core.annotation.DateInput;
import com.formatic.core.annotation.EmailInput;
import com.formatic.core.annotation.ColorInput;
import com.formatic.core.annotation.DateTimeInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.RangeInput;
import com.formatic.core.annotation.TimeInput;
import java.time.LocalDate;

public class ContactForm {
    @TextInput(label = "Name", required = true, maxLength = 80)
    private String name;

    @EmailInput(required = true)
    private String email;

    @DateInput
    private LocalDate preferredDate;

    @ColorInput(defaultValue = "#336699")
    private String favoriteColor;

    @ColorInput(alpha = true)
    private String overlayColor;

    @DateTimeInput(min = "2025-01-01T09:00", step = "60")
    private LocalDateTime appointment;

    @TimeInput(min = "09:00", max = "17:00", step = "300")
    private LocalTime meetingTime;

    @RangeInput(min = 0, max = 100, step = 5, defaultValue = "50")
    private int rating;
}
```

Formatic's Spring integration builds field metadata from the annotations and renders it with Thymeleaf templates. `@ColorInput` supports opaque colors by default and can enable alpha-channel editing with `alpha = true`. The HTML `datetime-local`, `time`, and `range` controls support min/max/step constraints; see the [User Guide](docs/USER_GUIDE.md) for details.

Use `@NestedForm` to include a single nested DTO with Spring-compatible names such as
`address.street`. HTML ID styles are configurable in `application.properties`;
see [nested DTOs](docs/USER_GUIDE.md#nested-dtos).

## 🎨 CSS Framework Support

| Framework | Layouts |
|---|---|
| Bootstrap | Vertical and horizontal |
| Tailwind CSS | Vertical and responsive two-column horizontal |
| Bulma | Vertical and responsive two-column horizontal |

The bundled templates render the form; include the corresponding CSS framework in your application. See [CSS and layout options](docs/USER_GUIDE.md#testing-the-example-application).

## 🔧 Advanced Topics

The [User Guide](docs/USER_GUIDE.md) covers field constraints and validation, metadata builder modes, hybrid forms, accessibility, file uploads, [dynamic options and their limits](docs/USER_GUIDE.md#dynamic-options), [internationalization](docs/USER_GUIDE.md#internationalization), [template structure and overrides](docs/USER_GUIDE.md#thymeleaf-template-structure-and-overrides), and example endpoints.

## 🧪 Running the Example

Start the demo application from the repository root:

```bash
./gradlew :formatic-example:bootRun
```

Examples:

```text
# Bootstrap vertical (default)
http://localhost:8080/form?class=com.formatic.example.dto.Editor&cssLibrary=BOOTSTRAP

# Bulma responsive two-column
http://localhost:8080/form?class=com.formatic.example.dto.Editor&cssLibrary=BULMA&formLayout=HORIZONTAL

# Tailwind vertical
http://localhost:8080/form?class=com.formatic.example.dto.Editor&cssLibrary=TAILWIND
```

See the [example application guide](docs/USER_GUIDE.md#testing-the-example-application) for builder modes, prefilled forms, and hybrid forms.

## 🤝 Contributing

Issues and pull requests are welcome. See [Contributing](docs/USER_GUIDE.md#contributing) for contribution guidance.

## 📄 License

Formatic is licensed under the [Apache License 2.0](LICENSE).
