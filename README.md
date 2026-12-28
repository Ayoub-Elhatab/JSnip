<p align="center">
  <img src="src/main/resources/icons/icon.png" alt="JSnip icon" width="128">
</p>

<h1 align="center">JSnip</h1>

<p align="center">A JavaFX desktop app for running short Java snippets, built on the JShell API.</p>
<p align="center">
  <img src="https://img.shields.io/badge/Java-21%2B-007396" alt="Java 21+">
  <img src="https://img.shields.io/badge/JavaFX-21-0ea5e9" alt="JavaFX 21">
  <img src="https://img.shields.io/badge/Maven-3.8%2B-c71a36" alt="Maven 3.8+">
  <img src="https://img.shields.io/badge/version-1.0.0-2563eb" alt="Version 1.0.0">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-97ca00" alt="MIT license"></a>
</p>

## Features

- Multiple independent sessions in tabs
- Java syntax highlighting, completion and Javadoc popups
- Compile error underlines before you run
- Inspector for variables, methods, types and imports
- Table view for lists, maps, arrays and records
- Saved snippets, persistent history and session autosave
- Add JARs, class folders or Maven dependencies
- Open and save `.jsh` scripts
- Dark and light themes with a custom title bar

## Requirements

- JDK 21 or later
- Maven on your `PATH` (also used to download dependencies)

## Run

```bash
git clone https://github.com/Ayoub-Elhatab/jsnip.git
cd jsnip
mvn javafx:run
```

## Usage

| Action | Control |
|---|---|
| Run the snippet | `Enter` |
| New line | `Shift+Enter` |
| Complete | `Tab` |
| Show documentation | `Ctrl+Space` |
| New session | `Ctrl+N` |
| Open script | `Ctrl+O` |
| Save script | `Ctrl+S` |
| Open the table view | Double-click a variable |
| Interrupt running code | **Stop** button |

## Data

Everything is stored in `~/.jsnip`. Code in `~/.jsnip/startup.jsh` runs in every new session.

Restoring a session re-runs its saved declarations, including their initializers. Statements such as loops are not replayed.

## Author

**Ayoub Elhatab**

- GitHub: [Ayoub-Elhatab](https://github.com/Ayoub-Elhatab)
- LinkedIn: [ayoub-elhatab](https://www.linkedin.com/in/ayoub-elhatab/)

## License

Released under the [MIT License](LICENSE).