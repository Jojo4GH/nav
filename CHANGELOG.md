## [Unreleased]

### What's Changed
* Add configurable default macros for most built-in menu actions, plus new macro operations and conditions; macros can be styled, disabled, and merged by ID by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/106
* Improve macro interactions with prompt choice handlers, error traces, and navigation hints that wrap instead of truncating by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/106
* Add dialog presentation options, including hiding the main table while a prompt is open by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/107
* Add the `directoryName` macro property, prompt choices derived from expressions with `choicesFrom`, and support for quoted keys in macro expressions by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/108

## [1.5.2] - 2025-12-10

### What's Changed
* Fix cursor state after command execution by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/96
* Fix filtering for hidden items by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/98

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.5.1...v1.5.2

## [1.5.1] - 2025-10-21

### What's Changed
* Add ability to check for updates with `--check-update` by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/87
* Add `--completion` command line option by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/92
* Fix path rendering and input handling by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/76
* Fix inconsistent styling of `--init-help` and `install.sh` by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/78
* Fix local keyboard layout and mouse input on Windows by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/79
* Fix unintuitive macro behaviour by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/85
* Fix some wrapping issues with long lines by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/89
* Fix unintuitive exit navigation by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/91
* Fix performance issues for filtering by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/90
* Improved README.md by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/73 and https://github.com/Jojo4GH/nav/pull/77

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.5.0...v1.5.1

## [1.5.0] - 2025-10-10

### What's Changed
* Add advanced macros (experimental) by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/71
  New experimental macros that can directly interact with nav and will eventuall superseed the existing entry macros.
  See the [README.md](https://github.com/Jojo4GH/nav/blob/2d05179ef4a3076d057ebc9eeb5ebe10e4be694c/README.md#-macros-experimental) for more details.
* Add support for hidden entries by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/69
* Handle global errors gracefully by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/67
* Add support for YAML config by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/70
* Improve command line help by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/67

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.5...v1.5.0

## [1.4.5] - 2025-10-02

### What's Changed
* Add multiple default themes and improve theming options by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/61
* Add terminal & accessibility rendering modes by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/61
  * If some terminal capabilities are not detected nav can now automatically switch to other rendering modes to still be usable.
  * This can also be controlled by the `--render` and `--force-ansi` command line options and by the accessibility config options.
* ESC now exits PageDown menu when open by @lrsvmb in https://github.com/Jojo4GH/nav/pull/57
* Improve automatic cursor placement by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/60
  * The cursor now tries to stay as close as possible to the last position.
  * An exception is made while narrowing the filter where the best possible match is used.
* Increase default maximum visible entries from 20 to 40 by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/58
* Auto prioritize actions by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/59
* Update dependencies by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/63

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.4...v1.4.5

## [1.4.4] - 2025-09-29

### What's Changed
* Fix and improve handling of symbolic links by @erik-ost and @Jojo4GH in https://github.com/Jojo4GH/nav/pull/52, https://github.com/Jojo4GH/nav/pull/50
  * Fix detection of symlinks on windows (for symlinks to files)
  * Show destinations of symlinks and render them in nav style
  * Add ability to navigate with symlinks (only symlinks to directories or files)
* Distinguish simple and complex command execution by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/53
  * Complex commands now require a specified shell to be interpreted correctly
* Add continuous Integration & detekt by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/44

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.3...v1.4.4

## [1.4.3] - 2025-09-26

### What's Changed
* Better CLI & config by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/46
  * More documentation
  * Add `--config` to explicitly specify the config file to use
  * Add `--editor` to explicitly specify the editor to use
  * Add `--edit-config` to open the current config file in the editor
  * Fix an issue with spaces in editor paths
* This release is also the first to include `deb` packages

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.2...v1.4.3

## [1.4.2] - 2025-09-25

### What's Changed
* Add dynamic defaults for editor + Improve handling of commands by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/31
* Added user and group column for linux by @erik-ost in https://github.com/Jojo4GH/nav/pull/36
* Fix macro command escaping in README by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/38
* Add support for hardlink count by @lrsvmb in https://github.com/Jojo4GH/nav/pull/39
* Fix stat computation on linux by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/40
* Better columns by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/37

#### New Contributors
* @lrsvmb made their first contribution in https://github.com/Jojo4GH/nav/pull/39

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.1...v1.4.2

## [1.4.1] - 2025-09-10

### What's Changed
* Added cursor when running custom commands by @erik-ost in https://github.com/Jojo4GH/nav/pull/27
* Add filter cursor by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/28
* Fix missing discard command key by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/28
* Fix install path in PKGBUILD by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/21
* Add handling and UI for errors from stat of entry by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/24

#### New Contributors
* @erik-ost made their first contribution in https://github.com/Jojo4GH/nav/pull/27 ❤️

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.4.0...v1.4.1

## [1.4.0] - 2025-07-14

### What's Changed
* **New!** Custom entry macros by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/19 (see [README.md](https://github.com/Jojo4GH/nav/blob/master/README.md#entry-macros) for details)
* Upgrade dependencies by @Jojo4GH

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.3.1...v1.4.0

## [1.3.1] - 2025-04-22

### What's Changed
* Support shift tab for reverse navigation (#13) by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/15
* Update Nix installation instructions by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/14
* Update to version 1.3.1 by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/16

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.3.0...v1.3.1

## [1.3.0] - 2025-03-30

### What's Changed
* Upgrade versions by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/10
* Add auto completion configurations by @Jojo4GH in https://github.com/Jojo4GH/nav/pull/11
  * Add new `autocomplete.style` config for the behavior of the auto complete feature
  * Add new `autocomplete.autoNavigation` config for auto navigation on completion (as requested in #9)

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.2.1...v1.3.0

## [1.2.1] - 2024-11-05

### What's Changed
#### Fixed
* Fix #6: Add -f to rm in init script in https://github.com/Jojo4GH/nav/pull/7
* Fix crash if modification dates are in the future in https://github.com/Jojo4GH/nav/pull/8

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.2.0...v1.2.1

## [1.2.0] - 2024-09-26

### What's Changed
#### Added
- New menu for more actions (https://github.com/Jojo4GH/nav/pull/5): "New file", "New directory", "Run command here" and "Delete"

#### Fixed
* Fix permission error (https://github.com/Jojo4GH/nav/pull/3)
* Support terminal height limiting (https://github.com/Jojo4GH/nav/pull/4)

**Full Changelog**: https://github.com/Jojo4GH/nav/compare/v1.1.1...v1.2.0

## [1.1.1] - 2024-07-31

### What's Changed
- Added a check to automatically check for correct initialization setup

## [1.1.0] - 2024-07-31

### What's Changed
#### Changed
- Installer script for Linux
- Zsh support
- UI improvements

#### Fixed
- Fixed escape key not working on Linux
- Fixed other small bugs

## [1.0.0] - 2024-07-28

### What's Changed
First releases are always exciting!