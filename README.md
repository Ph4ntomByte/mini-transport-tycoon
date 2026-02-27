# Mini Transport Tycoon

The game takes place on a 2-dimensional top-down map featuring cities, industrial facilities, and a predefined road network connecting them. The player can build roads, place stops on the road network, purchase road vehicles, define routes, and use them to transport goods and/or passengers. The game runs in real-time, but the speed of the game can be accelerated


## Team — CSSR

| Name | Subtasks |
|---|---|
| Carlos Eduardo Chavarría Centeno | Minimap, Persistence |
| Rauf Suleymanov | Forests, Rivers & Lakes |
| Samir Rafiei | Garage, City Growth |
| Khamitsashvili Tornike | Traffic Lights |

## Subtasks

| Feature | Description | Complexity |
|---|---|---|
| Forests | Trees grow and spread across the map over time. Roads can be built through forests at extra cost. | 0.5 |
| Rivers & Lakes | Water tiles form rivers and lakes. Three bridge types with different costs and speed limits. | 0.5 |
| Garage | Player-built garages for purchasing, maintaining, and selling vehicles. Vehicles auto-return for maintenance. | 0.5 |
| City Growth | Cities expand over time. Growth is faster when they receive regular deliveries. | 0.5 |
| Minimap | Scrollable map larger than the screen with a navigable minimap for orientation. | 0.5 |
| Persistence | Save and load game state across multiple save slots. Vehicles resume from their saved position. | 0.5 |
| Traffic Lights | Player-configurable traffic lights at intersections with per-direction timing control. | 1.0 |

**Total complexity: 2.0 (base game) + 4.0 (subtasks) = 6.0 units**

## Tech Stack

- **Language:** Java 21
- **GUI Framework:** JavaFX 21
- **Build Tool:** Gradle
- **Architecture:** MVC (Model-View-Controller)
- **Testing:** JUnit 5, Mockito
- **Coverage:** JaCoCo
- **CI/CD:** GitLab CI

## Project Structure
```
src/
├── main/java/hu/elte/cssr/
│   ├── model/          # Game logic — map, entities, vehicles, economy
│   ├── controller/     # Game engine, managers, controllers
│   └── view/           # JavaFX UI — map rendering, panels, HUD
└── test/java/hu/elte/cssr/
    └── model/          # Unit tests for all model classes
```

## Running the Project
```bash
./gradlew run
```

## Running Tests
```bash
./gradlew test
```

## Building a JAR
```bash
./gradlew jar
```

## Project Wiki

Full documentation including requirements, use case diagrams, wireframes, user stories,
and class diagrams is available on the [wiki_page:Home]