# MultiThemer

[ ![Maven Central Version](https://img.shields.io/maven-central/v/io.github.mini-stren/multithemer?style=flat-square) ](https://central.sonatype.com/artifact/io.github.mini-stren/multithemer/overview)
[![License](https://img.shields.io/badge/License-Apache_2.0-orange.svg?style=flat-square)](https://opensource.org/licenses/Apache-2.0)

An Android library that provides an easy way to use as many app themes as you would like to.

MultiThemer saves the last used application theme and restores it on app launch.

| `MultiThemerListFragment` | Active theme applied to every activity |
|:---:|:---:|
| ![Themes list](img/screens/1.5.0/Screenshot_20250407_141101.png) | ![Theme applied](img/screens/1.5.0/Screenshot_20250407_141215.png) |

More screenshots of previous releases are available in [`img/screens`](img/screens).

## Demo

<a href='https://play.google.com/store/apps/details?id=com.ministren.demoapp.multithemer'><img alt='Get it on Google Play' src='https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png' width='20%' height='20%' /></a>

A demo app using the MultiThemer library is available on
<a href='https://play.google.com/store/apps/details?id=com.ministren.demoapp.multithemer'>Google Play</a>.

You can also check the <a href='https://github.com/Mini-Stren/MultiThemer/releases'>releases page</a>
for a manual `.apk` download.

The source code of the demo app is
<a href='https://github.com/Mini-Stren/MultiThemer/tree/master/app'>available here</a>.

## Requirements

- `minSdk` 23 or higher.
- `androidx.appcompat` and `com.google.android.material` are used by the bundled activities,
  fragment and themes. The predefined `THEME` styles derive from
  `Theme.MaterialComponents.DayNight.NoActionBar`, and the activity, fragment and list item
  layouts are Material Components widgets, so host your app in a Material Components theme.
- `MultiThemer` must be initialized before any other method is called,
  otherwise it throws an `IllegalStateException`.

## Setup

### Gradle

Kotlin DSL:

```kotlin
dependencies {
    implementation("io.github.mini-stren:multithemer:1.6.0")
}
```

Groovy DSL:

```gradle
dependencies {
    implementation 'io.github.mini-stren:multithemer:1.6.0'
}
```

### Maven

```maven
<dependency>
  <groupId>io.github.mini-stren</groupId>
  <artifactId>multithemer</artifactId>
  <version>1.6.0</version>
  <type>aar</type>
</dependency>
```

## Usage

Define your themes in application resources,
or use the 20 predefined themes in the `THEME` enum class.

Every theme is represented by a [ColorTheme](multithemer/src/main/java/com/ministren/multithemer/ColorTheme.kt),
which pairs a stable `tag` with a theme `styleResID`.
The tag is the value persisted in `SharedPreferences`, so treat it as an immutable identifier:
renaming the tag of an already shipped theme resets the saved selection of your users.

### Initialization

Initialize `MultiThemer` in your `Application` class using the `build(Application)` method.

`build(Application)` returns a `Builder`, which you can use to add themes,
set the icon to use in the recent apps list,
set the `SharedPreferences` that will be used to save the theme tag after a theme change,
and set one of the themes as the default one.
Call `initialize()` last.

```kotlin
// Kotlin
MultiThemer.build(this)
    .useAppIcon(R.mipmap.ic_launcher)
    .addTheme("Red", R.style.Red)
    .addTheme("Indigo", R.style.Indigo, true)
    .addTheme("Blue", R.style.Blue)
    .addTheme("Green", R.style.Green)
    .addTheme("Orange", R.style.Orange)
    .initialize()
```

```java
// Java
MultiThemer.INSTANCE.build(this)
    .useAppIcon(R.mipmap.ic_launcher)
    .addTheme("Red", R.style.Red)
    .addTheme("Indigo", R.style.Indigo, true)
    .addTheme("Blue", R.style.Blue)
    .addTheme("Green", R.style.Green)
    .addTheme("Orange", R.style.Orange)
    .initialize();
```

`Builder.addTheme()` has three overloads, accepting a `ColorTheme`, a `THEME` or a `tag` plus `styleResID`.
A theme can only be added once: adding two themes with the same tag or the same style resource id
throws an `IllegalArgumentException`.

If you do not call any of the `Builder.addTheme()` methods,
the themes list is automatically filled with all the predefined `THEME` themes.
`THEME.INDIGO` is used as the default theme, or you can change it with `Builder.setDefault(THEME)`.

When adding your own themes with one of the `Builder.addTheme()` methods,
don't forget to pass `isDefault = true` for at least one of them;
otherwise the first theme in the list is used as the default one.

`Builder.setSharedPreferences(SharedPreferences)` is optional.
`PreferenceManager.getDefaultSharedPreferences` is used by default.
The saved tag is restored on the next app launch, unless it is not part of the themes list,
in which case the default theme is stored instead.

### Change themes

To let your activities automatically apply the active application theme
and restart after a theme change, extend them from `MultiThemeActivity`.

```kotlin
class MainActivity : MultiThemeActivity(R.layout.activity_main)
```

The theme is applied before `super.onCreate`, so the activity
is drawn with the correct colors on the first frame.
`MultiThemeActivity` follows the persisted tag, both through a preference change listener
and by comparing the tag in `onStart()` (the listener is unregistered while the activity is stopped).
Calling `MultiThemer.changeTheme()` therefore recreates the started activities for you.
Call it from the main thread.

You can use `MultiThemerListFragment` to present all the app's themes and
give users an easy way to switch between them:

```kotlin
supportFragmentManager.beginTransaction()
    .replace(R.id.container, MultiThemerListFragment())
    .commit()
```

or use `ListFragmentAdapter` to build your own list from `MultiThemer.getThemesList()`.
Call `ListFragmentAdapter.refreshSelection()` when the active theme may have changed
while the adapter is attached to a host that does not recreate itself,
which is exactly what `MultiThemerListFragment` does in `onResume()`.

Finally, you can use `MultiThemer.getThemesList()` and `MultiThemer.getActiveTheme()`
to write a completely custom theme chooser.

### Runtime API

| Method | Returns | Description |
|---|---|---|
| `getThemesList()` | `List<ColorTheme>` | Snapshot of the themes list taken at initialization. |
| `getActiveTheme()` | `ColorTheme?` | Theme matching the active tag, or `null` if it is not in the list. |
| `getTheme(tag: String)` | `ColorTheme?` | Looks a theme up by tag. |
| `getTheme(styleResID: Int)` | `ColorTheme?` | Looks a theme up by style resource id. |
| `getSavedThemeTag()` | `String` | Tag saved after the last theme change, or a placeholder if none was saved yet. |
| `getSavedThemeTagOrNull()` | `String?` | Same value, but `null` when no theme was saved yet. |
| `changeTheme(theme: ColorTheme?)` | `Boolean` | Sets the active theme. `false` if it is `null`, not in the list, or already active. |
| `changeTheme(tag: String)` | `Boolean` | Same, looked up by tag. |
| `changeTheme(styleResID: Int)` | `Boolean` | Same, looked up by style resource id. |
| `changeTheme(theme: THEME)` | `Boolean` | Same, using a predefined theme. |
| `setLoggingEnabled(enabled: Boolean)` | `Unit` | Turns the library's info and debug logs on or off. Warnings and errors are always logged. |
| `applyThemeTo(activity: Activity)` | `Unit` | Applies the active theme to an activity. Called for you by `MultiThemeActivity`. |

`changeTheme()` only returns `true` when the active theme actually changed.
Ignore the return value when you only need the side effect of persisting the theme;
use it when you need to know whether a restart of your UI is required.

`ColorTheme` exposes `tag` and `styleResID`, plus `getColorPrimary()`, `getColorPrimaryDark()`,
`getColorSecondary()` (Material Components themes only) and `getAttrColor(attr)` for resolving
any other attribute declared by the theme.

## R8 / ProGuard

No manual keep rules are required. The library ships as a non-minified AAR and does not
rely on reflection, so `MultiThemer` and its public API survive shrinking as-is.
Consumer keep rules, should the library ever need any, are published through
[`src/main/keepRules`](multithemer/src/main/keepRules) and applied by R8 automatically.

# License

```
Copyright 2017-2025 Mini-Stren

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
