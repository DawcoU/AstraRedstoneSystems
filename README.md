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
- **Memory & Timing:** RS-Latch, T-Flip-Flop, and enhanced repeaters with delays up to several seconds. ⏱️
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

Both WorldEdit and FAWE are supported, making it easy to build, edit, and transfer complex logic systems.

---

### 💡 Data Types & Universal Compatibility
AstraRedstoneSystems operates on distinct data types: **number**, **boolean**, and **string**.
- **The Data Cable (`CABLE_DATA`)** acts as a universal highway, transferring any data type seamlessly without mixing them up.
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
- **CABLE_DATA** ⚫: The universal data highway. Transfers text and numbers between data blocks without mixing them up with normal Redstone. Includes anti-echo protection!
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

Use `/gate computer MONITOR` to obtain a monitor and `/gate computer DATA_GPIO` to obtain a data GPIO gate.
- **CPU** 🖥️: Main execution unit for programmable gates. Fetches and runs program code stored in **ROM**.
  Right-click the CPU to open its GUI, then click the emerald block marked **Reload**. This restarts the program from the ROM directly behind the CPU and clears the CPU's registers. After uploading an updated script to the ROM, use Reload to run it from the beginning without breaking or replacing the gates.
- **ROM** 💾: Read-only program memory block. Stores the script uploaded via command so the **CPU** can read and execute it.
- **HDD** 💾: Stores values in numbered sectors. Use `READ`, `WRITE`, and `DELETE` to access them.
- **MONITOR** 🖥️: Displays messages sent by `PRINT` to nearby players.
- **GPIO** 🟠: Provides three redstone pins (`FRONT`, `LEFT`, `RIGHT`) that scripts can read or set HIGH/LOW.
- **DATA_GPIO** 🔹: Reads neighboring gates and writes data to adjacent data cables on its front, left, and right sides.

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

Programs have 16 registers: `R1` through `R16`. A register can hold one number, quoted string, or boolean (`true` / `false`). Registers do not need declarations. A register that has not been assigned a value is empty; clear it with `CLEAR R1`.

```asm
SET 42 TO R1
SET 3.5 TO R2
SET "hello" TO R3
SET true TO R4
SET R1 TO R5
CLEAR R5
```

`SET <value> TO <register>` assigns a literal. Strings need double quotes. `SET <source-register> TO <destination-register>` copies the value and type from one register to another. For example, `SET R1 TO R5` copies R1 into R5. `CLEAR` empties its register; using an empty register in a math or device write instruction is an execution error.

##### Reading CPU inputs

`LOAD <side> TO <register>` reads the data value exposed by the gate next to that CPU side. The available sides are `LEFT`, `RIGHT`, and `FRONT`.

```asm
LOAD FRONT TO R1
LOAD LEFT TO R2
```

`LOAD` reads a gate's data output. To read a physical redstone input through a computer pin, use a GPIO command instead.

##### Math

All math commands write their result to the destination after `TO`. Separate multiple operands with commas. Each operand can be a number or a register containing a number.

| Command                             | Operands  | Result                           |
|:------------------------------------|:----------|:---------------------------------|
| `ADD a, b TO R1`                    | 2         | `a + b`                          |
| `SUB a, b TO R1`                    | 2         | `a - b`                          |
| `MUL a, b TO R1`                    | 2         | `a × b`                          |
| `DIV a, b TO R1`                    | 2         | `a ÷ b`                          |
| `MOD a, b TO R1`                    | 2         | Remainder of `a ÷ b`             |
| `POW a, b TO R1`                    | 2         | `a` raised to power `b`          |
| `MIN a, b TO R1` / `MAX a, b TO R1` | 2         | Smaller / larger value           |
| `ROOT a, n TO R1`                   | 2         | The `n`th root of `a`            |
| `HYPOT a, b TO R1`                  | 2         | Hypotenuse for sides `a` and `b` |
| `SQRT a TO R1`                      | 1         | Square root of `a`               |
| `ABS a TO R1`                       | 1         | Absolute value of `a`            |
| `AVG a, b, ... TO R1`               | 1 or more | Average of all operands          |

Examples:

```asm
ADD R1, 10 TO R1
DIV R1, 2 TO R2
SQRT R2 TO R3
AVG R1, R2, 10 TO R4
```

Division or modulo by zero, a negative square-root input, a zero root degree, or a non-numeric register stops the current program with an execution error.

##### Boolean operations

Boolean instructions accept registers containing `true` or `false`. Binary operations take two comma-separated registers; `NOT` takes one.

```asm
AND R1, R2 TO R3
OR R1, R2 TO R4
XOR R1, R2 TO R5
NAND R1, R2 TO R6
NOR R1, R2 TO R7
XNOR R1, R2 TO R8
NOT R1 TO R9
```

`AND`, `OR`, and `XOR` have their usual meanings. `NAND`, `NOR`, and `XNOR` are their negated forms. The result is stored as a boolean. Supplying an empty or non-boolean input register stops the program with an error.

##### Conditions and comparisons

Use conditions in an `IF` or `WHILE` header. Values can be registers or literals. Keep the two sides the same type: a number compares with a number, a string with a string, and a boolean with a boolean. A type mismatch evaluates to `false` and writes a warning to the server console.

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

The CPU executes up to 1,000 instructions per server tick, then continues on a later tick. An always-true `WHILE` therefore keeps the program running; it does not pause or sleep between iterations.

##### Device commands

Device commands address hardware by its ID after `IN`. Communication commands wait for their device's reply before the CPU continues.

| Command                         | Behavior                                                                                                      |
|:--------------------------------|:--------------------------------------------------------------------------------------------------------------|
| `READ SECTOR 4 TO R1 IN HDD_1`  | Reads a sector into a register. HDD sectors are numbered 1–50. A missing sector produces an empty/null value. |
| `WRITE R1 TO SECTOR 4 IN HDD_1` | Stores a number, string, or boolean from a register in a sector. The register must not be empty.              |
| `DELETE SECTOR 4 IN HDD_1`      | Deletes the sector's stored value.                                                                            |
| `PRINT "Hello" IN MONITOR_1`    | Sends a message to players within 3 blocks of the monitor; the CPU continues without waiting for a reply.     |

`PRINT` supports Minecraft color codes such as `&a` and register placeholders such as `%R1%`:

```asm
PRINT "&eResult: &6%R1%" IN MONITOR_1
```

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

`DATA_GPIO` uses three pins relative to its facing direction: `FRONT`, `LEFT`, and `RIGHT`. Reading accepts any neighboring gate with an `out` value. The returned value keeps its type. If the gate has no data, the register receives null.

```asm
READ INPUT LEFT TO R1 IN DATA_GPIO_1
SET R1 TO OUTPUT FRONT IN DATA_GPIO_1
CLEAR OUTPUT RIGHT IN DATA_GPIO_1
```

`SET <value> TO OUTPUT <pin> IN DATA_GPIO_1` writes to the adjacent `CABLE_DATA` at that pin. Other neighboring gate types are left unchanged. `CLEAR OUTPUT <pin> IN DATA_GPIO_1` and `DELETE OUTPUT <pin> IN DATA_GPIO_1` remove the value from that cable.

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
