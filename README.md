# CSSR - Transport Tycoon

## Synopsis

The game takes place on a 2-dimensional top-down map featuring cities, industrial facilities, and a predefined road network connecting them. The player can build roads, place stops on the road network, purchase road vehicles, define routes, and use them to transport goods and/or passengers. The game runs in real-time, but the speed of the game can be accelerated

## Members

- Carlos Eduardo Chavarría Centeno
- Rauf Suleymanov
- Samir Rafiei
- Khamitsashvili Tornike

## Subtasks

#### Rauf

1. Forests _\[0.5 complexity\]_
2. Rivers and Lakes _\[0.5 complexity\]_

#### Samir

3. Garage _\[0.5 complexity\]_
4. City Growth _\[0.5 complexity\]_

#### Carlos

5. Minimap _\[0.5 complexity\]_
6. Persistence _\[0.5 complexity\]_

#### Tornike

7. Traffict lights _\[1.0 complexity\]_

## Functional Requirements

### 1. Map and Environment

**1-** The system shall operate on a 2D grid-based map.

**2-** The map shall contain pre-placed cities and industrial facilities occupying multiple tiles.

**3-** Roads shall not be built on tiles occupied by cities or facilities.

**4-** The system shall visually display cities, facilities, roads, vehicles, stops, and routes.

---

### 2. Road Construction

**5-** The player shall be able to build roads on empty tiles for a defined cost.

**6-** Vehicles shall travel only on the road network.

---

### 3. Goods and Transport

**7-** The system shall include at least three types of goods and passengers.

**8-** Industrial facilities shall produce and/or consume specific goods.

**9-** Cities shall demand passengers and/or finished goods.

**10-** Demand shall change gradually over time.

---

### 4. Vehicles

**11-** The system shall include road vehicles for goods and buses for passengers.

**12-** At least two vehicle types per category shall exist with different speed, capacity, and maintenance cost.

**13-** Vehicles shall follow assigned routes between stops.

**14-** Only one vehicle per direction may occupy a road tile at a time.

---

### 5. Stops and Routes

**15-** The player shall be able to place stops on road tiles.

**16-** Vehicles shall operate on circular routes defined by the player.

**17-** A stop may belong to multiple routes.

---

### 6. Economy

**18-** The player shall start with an initial capital.

**19-** The system shall generate income from successful deliveries.

**20-** The system shall deduct costs for roads and vehicle purchases.

**21-** The game shall end if the player's capital becomes negative.

---

### 7. Time Management

**22-** The game shall run in continuous time.

**23-** The system shall provide pause, normal, fast, and very fast speed settings.

## Non-Functional Requirements

1. Technology & Platform
   - Language: Java (with JavaFX for GUI)
   - Build tool: Maven
   - IDE: IntelliJ IDEA

2. Performance
   - The game must maintain a smooth frame rate.
   - Map rendering must handle at least a 64×64 tile grid without noticeable lag.

3. Usability
   - The UI must be intuitive; a new player should be able to place a road and assign a vehicle within 5 minutes without reading documentation.
   - All interactive elements must have clear visual feedback (hover, click).

4. Maintainability
   - Code must follow object-oriented design principles (SOLID).
   - Each team member's subtask must be implemented as a clearly separated module/package.

6. Portability
   - The application must run on Windows, macOS, and Linux without code changes.