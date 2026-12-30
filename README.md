# 🌌 AstraRedstoneSystems
**Build complex redstone systems without cables using logic blocks, memory, timers, wireless signals and data processing.**

Created and maintained with 💻 from Poland by DawcoU 🇵🇱

AstraRedstoneSystems is a powerful tool for technical players and map makers, allowing you to create complex Redstone mechanisms using dedicated logic blocks. For newer Minecraft versions (1.18 - 26.4).
Developed in Java 17 and leveraging the Paper API for maximum efficiency, it is the perfect choice for Survival, Technical, and Mini-Game servers. 🚀🎮

⭐ AstraRedstoneSystems supports:

* Paper 📄
* Purpur 🟪
* Folia 🍃
* Arclight ⚡ (supported, but not recommended)
* Spigot 🚰 (supported, but not recommended)

⚠️ Spigot is supported, but it is not the recommended platform.
Some features may behave differently or cause compatibility issues.
Paper or its forks are strongly recommended for the best experience.

---

### 🚀 Key Features
- **Core Logic Gates:** Includes all basic gates like **NOT, AND, OR, XOR, NAND, NOR, XNOR**. 🧩
- **Data Processing:** Advanced gates for math, variables, and comparisons. 🔢
- **Memory & Timing:** RS-Latch, T-Flip-Flop, enhanced repeaters with delays up to several seconds, and programmable CPU delays. ⏱️
- **Long-Range Sensing:** Motion sensors that work at a distance. 📡
- **Multi-input gates:** Basic logic gates (e.g., AND, XOR, OR) can have 2-3 inputs 📥🚪🚪
- **Convenient Gate Configuration:** Easily edit gate settings through an intuitive GUI. 🖥️
- **Programmable CPU Scripts:** Write custom scripts executed by the **CPU** — a big, fun feature for tinkering and building more complex setups. 🧠

---

### 🏗️ WorldEdit & FAWE Integration

AstraRedstoneSystems integrates with **WorldEdit** and **FastAsyncWorldEdit (FAWE)**, allowing you to manage entire logic gate structures using familiar editing tools.

- **Copy & Paste:** Copy and paste complete structures containing logic gates while preserving their configuration and data.
- **Cut & Move:** Move gate structures to different locations without losing their functionality.
- **Rotate:** Rotate copied structures while preserving gate orientations and connections.
- **Schematic Support:** Save structures containing AstraRS gates as `.schem` files and load them on other locations or even different servers.
- **Cross-Server Transfers:** Share complex Redstone systems between servers using WorldEdit schematics.

The integration handles `//copy`, `//cut`, `//paste`, `//rotate`, `//flip`, `//undo`, `//redo`, and `//schem save/load`. Paste supports `-a`, `-o`, `-n`, `-s`, `-m`, `-v`, `-e`, and `-b`. Use `//rotate <Y> [X] [Z]` or `//flip [direction]`. Gate outputs must remain horizontal and gate structures require rotations in multiples of 90 degrees.

Sponge v2 and v3 schematics preserve AstraRS gate metadata. Device IDs are reassigned on paste when already in use. References written inside CPU scripts are unchanged. Commands are processed in order and FAWE edits finish before gate metadata is updated.

The clipboard integration is unavailable on Folia because edits may span multiple regions. Other WorldEdit commands and edits made by other plugins do not update AstraRS clipboard history.

---

### 💡 Data Types & Universal Compatibility
AstraRedstoneSystems operates on distinct data types: **number**, **boolean**, and **string**.
- **The Data Cable (`DATA_CABLE`)** acts as a universal highway, transferring any data type seamlessly without mixing them up.
- **Binary/Redstone Output Propagation:** **Every single binary gate (such as those from the Logic, Memory, and Time categories, or any block that outputs a standard Redstone signal)** **automatically transmits its state as a boolean (`true`/`false` or `1`/`0`) directly onto connected Data Cables** for other advanced blocks to use.
- **Alternative Redstone Input:** Conversely, any block that normally expects a standard Redstone power source can alternatively receive and interpret a boolean data signal coming directly from a Data Cable as an ON/OFF state!
- *Note:* Specialized processing gates (like **MATH**) strictly require valid numerical data and will reject raw string or boolean inputs if passed directly into their calculation slots.
- **Particle Signal Indicators:**
  - **Blue particles 🔵:** An input or output reads or sends **pure data only**, without a Redstone signal.
  - **Red / Green particles 🔴🟢:** An input or output indicates the **ON/OFF state** (alongside data where applicable).

---

### 🛠️ Commands & Permissions

| Command                           | Description                                               | Permission                 |
|:----------------------------------|:----------------------------------------------------------|:---------------------------|
| `/gate <category> <type>`         | Receive a specific logic gate block 🧩                    | `astrars.gates.<category>` |
| `/gate <category> <type> <param>` | Receive a gate with parameter (e.g. `DECODER 5`) ⚙️       | `astrars.gates.<category>` |
| `/ars help`                       | Displays the plugin help menu ❓                          | *None*                     |
| `/ars info`                       | Displays information about author, version, and license ℹ️ | *None*                     |
| `/ars reload`                     | Reloads configuration and language files ⚙️               | `astrars.reload`           |
| `/ars upload <name.ars>`          | Loads the script into the ROM 💾                          | `astrars.upload`           |

---

### 📖 Full Gate List & Documentation

All blocks have a predefined output direction (Front) based on where you look during placement. Inputs come from the Back, Left, or Right sides.

1. #### ⚙️ Logic Category (`/gate logic <type>`)
- **NOT** 🔴: Inverts the input signal from the back.
- **NOR** 🔴: Output ON only if all inputs sides are OFF.
- **AND** 🟡: Output ON only if both side inputs are ON.
- **OR** 🟡: Outputs ON if at least one input (Back or Sides) is ON.
- **BUFFER** 🟡: Isolates and passes the signal from the back forward.
- **PULSER** 🟡: Monostable circuit. Detects the rising edge from the back and triggers a clean **1-tick pulse** output, then instantly shuts down.
- **NAND** 🟠: Inverted AND. Output OFF only if both sides are ON.
- **XNOR** 🟠: Output ON if both side inputs are identical (both ON or both OFF).
- **NIMPLY** 🟠: NOT IMPLY. Output ON only if Sides are OFF.
- **XOR** 🟢: Exclusive OR. Output ON if side inputs are different.
- **IMPLY** 🟢: Output OFF only if Back is ON and Sides are OFF.
- **MUX** 🟢: Multiplexer. Passes the signal from the left or right side, depending on the status of the rear input. If the rear input is OFF, it takes the signal from the left side, and if ON, it takes the signal from the right side.

#### 💾 2. Memory Category (`/gate memory <type>`)
- **LATCH** 🔵: RS-Latch memory cell. Set input on one right side and Reset on the left side.
- **TFF** 🔷: Toggle Flip-Flop. Changes its output state (Toggles ON/OFF) every time it receives a short pulse from the back.
- **MEMORY_CELL** 🟦: It stores the binary signal at the back, takes the redstone signal at the right input, writes it to the middle of the gate and at the left input reads it and turns on the output.

#### 🔢 3. Numbers Category (`/gate number <type>`)
- **MATH** 🟦: Core calculator block. Takes numbers from Left and Right inputs, performs actions (`ADD`, `SUB`, `MUL`, `DIV`, `POW`, `MOD`, `MIN`, `MAX`, `SQRT`, `ROOT`, `AVG`, `ABS`, `HYPOT`), and sends the result forward.
- **DECIMAL_ACCUMULATOR** 🟦: Accumulates digits to form larger numbers (e.g., typing 1 then 2 creates 12). Resets immediately on side pulse.
- **COUNTER** ⬜: Increases/decreases its internal stored number based on side inputs.
- **COMPARATOR** 🔲: Compares two numbers from Left and Right sides. Supports `==`, `>`, `<`, `>=`, `<=`, `!=`. Outputs a redstone signal if true.
- **DECODER** 🔲: Outputs a Redstone signal if the incoming number from the back matches the preset target parameter.
- **RANDOM_NUMBER** 🔵: Generates a random number within a specified range.
- **NUMBER_SENDER** 🟤: Constant provider. Outputs a preconfigured number when powered from the back.

#### 🔲 4. Boolean Category (`/gate boolean <type>`)
- **RANDOM_BOOLEAN** 🔵: Generates a random true/false state when triggered.
- **BOOLEAN_SENDER** 🟤: Converts Redstone to Data. Outputs `true` if powered, and `false` if unpowered.

#### 🔤 5. String Category (`/gate string <type>`)
- **STRING_COMPARATOR** 🔲: Compares two text strings from the sides.
- **STRING_DECODER** 🔲: Outputs a Redstone signal if the incoming text matches the decoder's text parameter.
- **STRING_SENDER** 🟤: Constant text provider. Outputs a preset piece of text when powered.

#### 📊 6. Data Category (`/gate data <type>`)
- **DATA_CABLE** ⚫: The universal data highway. Transfers text and numbers between data blocks without mixing them up with normal Redstone. Includes anti-echo protection!
- **DISPLAY** ⬜: Text hologram display. Renders any incoming string/number from the back dynamically in the air.
- **TRANSISTOR** 🔴: Data valve. Passes data from the back to the front unless it is blocked by a side Redstone signal.
- **DISK** 🔷: The fixed String/Number memory cell on the back takes and stores incoming text or number and the sides are used to reset the cell.
- **RAM** 🟢: Volatile memory cell works the same as DISK but requires a constant redstone signal from the right side to store and hold the current value and the left side resets it.
- **BATTERY** 🟠: Energy storage cell. Charges when powered from the back and slowly decays over time. Outputs its current status as a percentage (e.g., `85%`).
- **DATA_DETECTOR** 🟢: Data presence sensor. Listens for signals from the back and turns ON its output only when valid data is received (such as text or a number). Remains OFF if the input is empty or has no data.

#### 📡 7. Space (Wireless) Category (`/gate space <type>`)
- **SENDER** 🟪: Bluetooth transmitter. Reads text/numbers or standard Redstone signals from the back and broadcasts them wirelessly to a specific channel.
- **RECEIVER** 🟪: Bluetooth receiver. Tunes into a channel, captures the transmitted data string or Redstone signal, and outputs it forward.
- **SENSOR** 🟥: Motion radar. Scans a configured radius and outputs a Redstone signal if a living entity is detected nearby.

#### ⏱️ 8. Time Category (`/gate time <type>`)
- **CLOCK** 🟢: Gated clock. Toggles its output only when the back input is actively powered.
- **REPEATER** 🟡: Advanced repeater. Allows custom delays up to several seconds without losing signal strength.

#### 💻 9. Computer Category (`/gate computer <type>`)
- **CPU** 🖥️: Main execution unit for programmable gates. Fetches and runs program code stored in **ROM**.
  Right-click the CPU to open its GUI, then click the emerald block marked **Reload**. This restarts the program from the ROM directly behind the CPU and clears the CPU's registers. After uploading an updated script to the ROM, use Reload to run it from the beginning without breaking or replacing the gates.
- **ROM** 💾: Read-only program memory block. Stores the script uploaded via command so the **CPU** can read and execute it.
- **HDD** 💾: Stores values in numbered sectors. Use `READ`, `WRITE`, and `DELETE` to access them.
- **MONITOR** 🖥️: Displays messages sent by `PRINT` to nearby players.
- **GPIO** 🟠: Provides three redstone pins (`FRONT`, `LEFT`, `RIGHT`) that scripts can read or set HIGH/LOW.
- **DATA_GPIO** 🔹: Reads neighboring gates and writes data to adjacent data cables on its front, left, and right sides.
- **KEYBOARD** ⌨️: Receives player chat input for a CPU waiting for that keyboard.
- **PSU** 🔋: Power supply unit. When powered by Redstone from the back, it energizes the **POWER_CABLE** network and adjacent **PIN** blocks.
- **POWER_CABLE** 🟠: Horizontal power cable. Carries power from **PSU** and beyond **MOTHERBOARD** (with per-block attenuation and orange particles).
- **PIN** 📌: Horizontal connection pin bridging cables/power and components (such as **MOTHERBOARD**, **CPU**, **ROM**, **HDD**, and **MONITOR**).
- **MOTHERBOARD** 🧩: Mainboard. Checks power through a **PIN**, detects a rising Redstone edge on its back (`POWER`), enters the `booted` state, and forwards power onto its output sides (`FRONT`, `LEFT`, `RIGHT`).

##### 🔌 Working Computer Layout

All power and network connections must stay **strictly horizontal** (`NORTH`, `SOUTH`, `EAST`, `WEST`).

```text
 [Redstone: PSU ON]
        │
        ▼
       PSU
        │
        ▼
   POWER_CABLE
        │
        ▼
       PIN
        │
        ▼
  ┌───────────────────┐
  │    MOTHERBOARD    │◀──── [Redstone: POWER / START]
  └─────────┬─────────┘
            │
            ▼
       POWER_CABLE
            │
    ┌───────┼────────┬────────┬────────┬────────┐
    │       │        │        │        │        │
    ▼       ▼        ▼        ▼        ▼        ▼
   PIN     PIN      PIN      PIN      PIN      PIN
    │       │        │        │        │        │
    ▼       ▼        ▼        ▼        ▼        ▼
   CPU     ROM    MONITOR    HDD    KEYBOARD   GPIO
```

---

### 📥 Installation

1. Download the `.jar` file from [Modrinth](https://modrinth.com/plugin/astraredstonesystems). 📥
2. Drop it into your `plugins` folder. 📂
3. Restart your server. 🔄
4. Customize your messages in the languages folder and settings in `config.yml`. 📝⚙️

---

### 🛠️ Other Projects
- 🛡️ **[AstraLogin](https://modrinth.com/plugin/astralogin)** — A comprehensive server security and authentication system designed to protect modern Minecraft servers. Featuring advanced login protection, multiple CAPTCHA verification modes, Premium Login, Anti-MultiAccount mechanisms, Two-Factor Authentication (2FA), suspicious activity detection, brute-force protection, and secure password hashing with **BCrypt and Argon2id** — alongside many other security features. 🔐⚡

---

# Links 💾

**GitHub AstraRedstoneSystems:** [GitHub](https://github.com/DawcoU/AstraRedstoneSystems) 🖥️

---

### 🌐 Support & Community
If you need help, want to report a bug, or follow the development by **DawcoU**, join our official Discord community:  
🔗 **[Join our Discord Server](https://discord.gg/XR9UUjZv)** 💬👥

---

### 📜 Creating Custom Scripts
Create a `.ars` script file inside the `scripts` folder in the plugin directory (for example, `kernel.ars`). Upload it with `/ars upload <name.ars>` while looking at the **ROM** block. Place the CPU so the ROM is directly behind it, opposite the CPU's facing/output direction.

#### AstraASM language guide

AstraASM is a line-based language: write one instruction per line in a `.ars` file stored in ROM and executed by a CPU. Commands and register names are case-insensitive. Blank lines are ignored. Indentation is optional and is only for readability; `END` marks where a block actually finishes. Text after `#` is a comment, except when the `#` is inside a quoted string.

Device IDs such as `HDD_1`, `MONITOR_1`, and `GPIO_1` are assigned when those gates are placed; use the ID belonging to the device you want to address.

##### Registers and values

Programs have 16 registers: `R1` through `R16`. A register can hold one number, quoted string, boolean (`true` / `false`), or an 8-bit raw byte (`[01]{8}`). Registers do not need declarations. A register that has not been assigned a value is empty; clear it with `CLEAR R1`.

```asm
SET 42 TO R1
SET 3.5 TO R2
SET "hello" TO R3
SET true TO R4
SET 00101001 TO R5
SET R1 TO R6
CLEAR R6
```

`SET <value> TO <register>` assigns a literal. Strings need double quotes. An 8-bit binary literal (exact 8 characters made only of `0` and `1`, e.g. `00101001`) is stored as a byte (`BYTE`); anything else falls back to standard number/literal parsing. `SET <source-register> TO <destination-register>` copies the value and type from one register to another. `CLEAR` empties its register; using an empty register in a math or device write instruction is an execution error.

##### Reading CPU inputs

`LOAD <side> TO <register>` reads the data value exposed by the gate next to that CPU side. The available sides are `LEFT`, `RIGHT`, and `FRONT`.

```asm
LOAD FRONT TO R1
LOAD LEFT TO R2
```

`LOAD` reads a gate's data output. To read a physical redstone input through a computer pin, use a GPIO command instead.

##### Math

All math commands write their result to the destination after `TO`. Separate multiple operands with commas. Each operand can be a number, a register containing a number, or a single-byte (`BYTE`) value interpreted as an unsigned number (`0`–`255`).

You can also chain operations left-to-right on the running result: the first operation takes its normal operand count, and each subsequent chained operation takes 1 operand and applies it to the current accumulator. `AVG`, `SQRT`, and `ABS` can only be used as standalone instructions and cannot be chained.

| Command                             | Operands  | Result                                    |
|:------------------------------------|:----------|:------------------------------------------|
| `ADD a, b TO R1`                    | 2         | `a + b`                                   |
| `SUB a, b TO R1`                    | 2         | `a - b`                                   |
| `MUL a, b TO R1`                    | 2         | `a × b`                                   |
| `DIV a, b TO R1`                    | 2         | `a ÷ b`                                   |
| `MOD a, b TO R1`                    | 2         | Remainder of `a ÷ b`                      |
| `POW a, b TO R1`                    | 2         | `a` raised to power `b`                   |
| `MIN a, b TO R1` / `MAX a, b TO R1` | 2         | Smaller / larger value                    |
| `ROOT a, n TO R1`                   | 2         | The `n`th root of `a`                     |
| `HYPOT a, b TO R1`                  | 2         | Hypotenuse for sides `a` and `b`          |
| `SQRT a TO R1`                      | 1         | Square root of `a`                        |
| `ABS a TO R1`                       | 1         | Absolute value of `a`                     |
| `AVG a, b, ... TO R1`               | 1 or more | Average of all operands (standalone only) |

Examples:

```asm
ADD R1, 10 TO R1
DIV R1, 2 TO R2
SQRT R2 TO R3
AVG R1, R2, 10 TO R4
ADD 5, 1, SUB 6 TO R1
ADD 10, 5, MUL 2, SUB 4 TO R1
```

Division or modulo by zero, a negative square-root input, a zero root degree, an empty or non-numeric/non-byte register, or chaining `AVG` stops the current program with an execution error.

##### Boolean operations

Boolean instructions accept registers containing booleans (`true` / `false`) or bytes (`BYTE`). A non-zero byte evaluates to `true`; `00000000` (or an empty byte array) evaluates to `false`. Binary operations take two comma-separated registers; `NOT` takes one.

```asm
AND R1, R2 TO R3
OR R1, R2 TO R4
XOR R1, R2 TO R5
NAND R1, R2 TO R6
NOR R1, R2 TO R7
XNOR R1, R2 TO R8
NOT R1 TO R9
```

Supplying an empty or incompatible input register stops the program with an execution error.

`AND`, `OR`, and `XOR` have their usual meanings. `NAND`, `NOR`, and `XNOR` are their negated forms. The result is stored as a boolean. Supplying an empty or incompatible input register (not a boolean or byte) stops the program with an error.

##### Regex matching, capture groups, and replacement

`REGEX` searches a quoted string or register value for the first match and stores its capture groups in the current execution context (`0` is the full match, `1+` are capturing groups). An unmatched optional group is stored as an empty string. `GROUP` reads a captured group into a register. `REPLACE` replaces all matches using a regex pattern; if the pattern is invalid or the replacement cannot be applied (for example, because a referenced replacement group does not exist), it falls back to literal text replacement.

```asm
REGEX "([A-Za-z]+)=([0-9]+)", R1
GROUP 0 TO R2
GROUP 1 TO R3
GROUP 2 TO R4
REPLACE "[^0-9]", "", R1 TO R5
```

If REGEX does not match or the pattern is invalid, execution stops with an error. GROUP requires an active REGEX match and an in-bounds index.

##### Conditions and comparisons

Use conditions in an `IF` or `WHILE` header. Values can be registers or primitive literals (numbers, quoted strings, and booleans). Numbers support equality and ordering comparisons; strings support equality and text-search comparisons; booleans support `==` and `!=`. Two `BYTE` values support `==` and `!=`, and a `BYTE` can also be compared numerically with a number. Other incompatible type combinations evaluate to `false` and write a warning to the server console.

- **Numbers:** `==`, `!=`, `>`, `<`, `>=`, `<=`
- **Strings:** `==`, `!=`, `EQUALS`, `EQUALS IGNORE CASE`, `CONTAINS`, `CONTAINS_IGNORE_CASE`, `STARTS_WITH`, `STARTS_WITH_IGNORE_CASE`, `ENDS_WITH`, `ENDS_WITH_IGNORE_CASE`
- **Booleans:** `R1 IS TRUE`, `R1 IS FALSE`, or equality/inequality such as `R1 == true`

String `==` and `!=` compare case-sensitively. `EQUALS` is an alias for `==`; use `EQUALS IGNORE CASE` when capitalization should not matter. Its aliases `EQUALS_IGNORE_CASE` and `EQUALS_IGNORECASE` are also accepted. Case-insensitive `CONTAINS`, `STARTS_WITH`, and `ENDS_WITH` use the `_IGNORE_CASE` suffix shown above.

Combine conditions with `NOT`, `AND`, `XOR`, and `OR`. Precedence, from strongest to weakest, is `NOT`, `AND`, `XOR`, `OR`. Use parentheses to make a condition's grouping explicit. Put spaces around the word operators.

```asm
IF (R1 > 0 AND R2 != 5) OR R3 IS TRUE:
    PRINT "&aCondition passed" IN MONITOR_1
END
```

##### Branches and loops

Block headers use a colon. Close every `IF`, `WHILE`, and `LOOP` with `END`. Indentation is optional, but consistent indentation makes nested blocks easier to read.

```asm
IF R1 == 1:
    WRITE R1 TO SECTOR 3 IN HDD_1
ELSE IF R1 == 2:
    PRINT "&eR1 is 2" IN MONITOR_1
ELSE:
    PRINT "&cR1 must be 1" IN MONITOR_1
END
```

An `IF` runs its body only when the condition is true. Add as many `ELSE IF` branches as needed, then optionally add one final `ELSE`. `ELSE IF` and `ELSE` may omit the colon, though using it consistently is recommended.

```asm
WHILE R1 > 0:
    SUB R1, 1 TO R1
END

LOOP 5:
    PRINT "This runs five times" IN MONITOR_1
END
```

`WHILE` checks its condition before each iteration. `LOOP <count>:` repeats exactly that many times; `LOOP 0:` skips its body. `BREAK` exits the nearest enclosing loop. `NEXT` skips the rest of the current iteration and begins the next one. Both can appear inside an `IF` nested in a loop. `END` always closes the innermost open block.

The CPU executes up to 1,000 instructions per server tick, then continues on a later tick. An always-true `WHILE` therefore keeps the program running; it does not pause or sleep between iterations. Keep loop bodies bounded or make sure their condition can eventually become false, because a tight loop can consume the full per-tick instruction budget continuously.

##### Functions (`FUNC` / `CALL` / `RETURN`)

Define functions at the top level with `FUNC PUBLIC <name>(<params>):` or `FUNC PRIVATE <name>(<params>):` and close with `END`. Parameter names cannot contain spaces. Functions share `R1`–`R16` with the CPU, while parameters stay local to the function frame.

```asm
FUNC PUBLIC add_offset(base, offset):
    ADD base, offset TO R1
    RETURN R1
END

CALL add_offset(R1, 10) TO R2
```

PUBLIC functions can be called from any loaded script; PRIVATE functions are visible only in the script where they are defined.

Duplicate function names across scripts (regardless of signature) trigger an error on CALL and stop execution.

`RETURN` is optional. It can return a register value, a local parameter, a number, a quoted string, a boolean, or an 8-bit binary literal. If a function returns a value and `CALL` omits `TO <register>`, execution stops with an error. If a function does not return a value and `CALL` specifies `TO <register>`, the assignment is ignored.

Device commands (including HDD reads/writes and WAIT) work inside functions, up to the same call depth limit of 10. Local function parameters can also be replaced/interpolated in text templates (such as `%param%` in `PRINT` and device commands), alongside register placeholders.

##### Device commands

Device commands address hardware by its ID after `IN`. Commands that require a reply pause the current CPU script until that reply arrives. `PRINT`, `SHUTDOWN`, and `RESTART` send their requests without waiting for a reply.

| Command                                                                    | Behavior                                                                                                                                                                                                                |
|:---------------------------------------------------------------------------|:------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `READ SECTOR 4 TO R1 IN HDD_1`                                             | Reads a sector into a register. HDD sectors are numbered 1–50 and stored as `{ "type", "data" }` (numbers as `double`, booleans, strings, or `BYTE`). Missing or corrupted sectors leave the target register unchanged. |
| `WRITE R1 TO SECTOR 4 IN HDD_1`                                            | Encodes a number (`double`), string, boolean, or byte from a non-empty register into a sector. Invalid or corrupted payloads are rejected without modifying the sector.                                                 |
| `DELETE SECTOR 4 IN HDD_1`                                                 | Deletes the sector's stored value.                                                                                                                                                                                      |
| `PRINT "Hello" IN MONITOR_1`                                               | Queues a message for players within 3 blocks of the monitor; the CPU continues without waiting for a reply.                                                                                                             |
| `READ INPUT FRONT TO R1 IN GPIO_1`                                         | Reads the selected GPIO input as a boolean. The command waits for the GPIO reply.                                                                                                                                       |
| `SET HIGH TO OUTPUT FRONT IN GPIO_1`                                       | Sets the selected GPIO output HIGH; `LOW` turns it off. The command waits for the GPIO reply.                                                                                                                           |
| `READ INPUT LEFT TO R1 IN DATA_GPIO_1`                                     | Reads the `out` value of the adjacent gate and preserves its data type. If there is no value, the destination register is left unchanged. The command waits for the DATA_GPIO reply.                                    |
| `SET R1 TO OUTPUT FRONT IN DATA_GPIO_1`                                    | Writes the value to the adjacent `DATA_CABLE`. The command waits for the DATA_GPIO reply.                                                                                                                               |
| `CLEAR OUTPUT FRONT IN DATA_GPIO_1` / `DELETE OUTPUT FRONT IN DATA_GPIO_1` | Removes the value from the adjacent `DATA_CABLE`; both forms are accepted and wait for the DATA_GPIO reply.                                                                                                             |

`SHUTDOWN IN MOTHERBOARD_1` and `RESTART IN MOTHERBOARD_1` are also valid device commands. They send a request to the motherboard without waiting for a reply; the motherboard performs the shutdown or restart as part of its computer-control cycle.

`PRINT` supports Minecraft color codes such as `&a` and register placeholders such as `%R1%`:

```asm
PRINT "&eResult: &6%R1%" IN MONITOR_1
```

##### Timed WAIT

`WAIT <amount> <unit>` pauses the current script for the specified duration before continuing execution.

| Unit                 | Duration            |
|:---------------------|:--------------------|
| `TICK` / `TICKS`     | 1 server tick       |
| `SECOND` / `SECONDS` | 20 server ticks     |
| `MINUTE` / `MINUTES` | 1,200 server ticks  |
| `HOUR` / `HOURS`     | 72,000 server ticks |

The amount must be greater than zero and within the supported tick range. Both singular and plural forms are accepted. Commands are case-insensitive.

Examples:

```asm
WAIT 1 TICK
WAIT 5 TICKS
WAIT 1 SECOND
WAIT 10 SECONDS
WAIT 1 MINUTE
WAIT 2 HOURS
```

Only the current script is paused. Other scripts, CPUs, and the Minecraft server continue running.

The duration is measured in server ticks, so the actual elapsed time may be longer if the server is lagging.

##### Motherboard control

Motherboard commands address a motherboard using its device ID. IDs such as `MOTHERBOARD_1`, `MOTHERBOARD_2`, and `MOTHERBOARD_3` are assigned when motherboards are placed.

| Command                     | Behavior                                                                                                  |
|:----------------------------|:----------------------------------------------------------------------------------------------------------|
| `SHUTDOWN IN MOTHERBOARD_1` | Turns off the motherboard and stops power propagation through its outputs. Connected CPUs stop executing. |
| `RESTART IN MOTHERBOARD_1`  | Completely resets the computer's volatile state and starts it again.                                      |

`RESTART` clears all volatile computer state, including CPU registers, execution contexts, active scripts, and pending tasks. It does not erase persistent data stored in ROM or HDD devices.

Examples:

```asm
SHUTDOWN IN MOTHERBOARD_1
RESTART IN MOTHERBOARD_1
```

##### KEYBOARD

Use `/gate computer KEYBOARD` to obtain a yellow concrete keyboard. Each placed keyboard receives an ID such as `KEYBOARD_1`. It has no particle effects.

Right-click the keyboard to connect. Your chat messages are intercepted while connected and are not broadcast. Right-click it again to disconnect. Connecting to another keyboard replaces the previous connection. Moving more than 5 blocks from the keyboard disconnects you automatically.

```asm
PRINT "Enter your name" IN MONITOR_1
WAIT TO KEYBOARD_1
READ KEYBOARD_1 TO R1
PRINT "Hello %R1%!" IN MONITOR_1
```

`WAIT TO KEYBOARD_1` pauses the current script until a connected player submits a message. This is different from the timed `WAIT <amount> <unit>` instruction, which resumes automatically after the specified duration.

Other scripts and the server continue running. The keyboard replies only to the requesting CPU. When several scripts are waiting, messages are delivered in request order. Messages without a waiting request are discarded silently.

`READ KEYBOARD_1 TO R1` consumes the received text and writes it to the register. If the keyboard was destroyed, the ID does not exist, or no value was received, the read leaves the register unchanged. A keyboard that still exists waits indefinitely for input.

##### GPIO pins

Each GPIO has three pins relative to the gate's facing direction: `FRONT`, `LEFT`, and `RIGHT`. `READ INPUT` stores a boolean in a register: any redstone power above zero is `true`; no power is `false`. `SET HIGH` and `SET LOW` control the selected output.

```asm
READ INPUT LEFT TO R1 IN GPIO_1

IF R1 IS TRUE:
    SET HIGH TO OUTPUT FRONT IN GPIO_1
ELSE:
    SET LOW TO OUTPUT FRONT IN GPIO_1
END
```

GPIO uses a redstone wall torch at the pin block as its output. `READ INPUT` checks the adjacent block directly when there is no wall torch. If a wall torch is present, including when set to LOW, it checks the block one step beyond the torch. GPIO commands wait for a reply before the CPU continues.

##### DATA_GPIO

`DATA_GPIO` uses three pins relative to its facing direction: `FRONT`, `LEFT`, and `RIGHT`. Reading checks the neighboring gate for an `out` value and preserves its type. If the gate has no data, the device replies with null and the destination register remains unchanged.

```asm
READ INPUT LEFT TO R1 IN DATA_GPIO_1
SET R1 TO OUTPUT FRONT IN DATA_GPIO_1
CLEAR OUTPUT RIGHT IN DATA_GPIO_1
```

`SET <value> TO OUTPUT <pin> IN DATA_GPIO_1` writes to the adjacent `DATA_CABLE` at that pin. Other neighboring gate types are left unchanged. `CLEAR OUTPUT <pin> IN DATA_GPIO_1` and `DELETE OUTPUT <pin> IN DATA_GPIO_1` remove the value from that cable.

Device writes also accept numbers, quoted strings, and booleans directly. The following examples send values without first assigning a register.

```asm
SET 1 TO OUTPUT LEFT IN DATA_GPIO_1
SET "hello" TO OUTPUT FRONT IN DATA_GPIO_1
SET true TO OUTPUT RIGHT IN DATA_GPIO_1
WRITE 42 TO SECTOR 1 IN HDD_1
WRITE "hello" TO SECTOR 2 IN HDD_1
WRITE false TO SECTOR 3 IN HDD_1
PRINT R1 IN MONITOR_1
PRINT 42 IN MONITOR_1
```

##### Calling other scripts and ending a program

`RUN SCRIPT <name>` loads `<name>.ars` from the plugin's `scripts` folder. Do not include `.ars` in the command. The called script shares all registers with the calling script. When the called script reaches its end, execution returns to the instruction after `RUN SCRIPT`.

```asm
RUN SCRIPT math_helpers
```

Script names may contain letters, numbers, `_`, and `-`, but no spaces or `.ars` suffix. At most ten scripts can be active at once, including the main program. `EXIT` ends only the script where it appears: in a script started with `RUN SCRIPT`, execution returns to the caller; in the main script, it ends the CPU program. Reaching the end of a called script has the same return behavior, while reaching the end of the main script stops execution. A syntax error, unmatched `END`, or block missing its `END` prevents the program from starting; the console reports the line and error.