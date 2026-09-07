# MJCompiler

<<<<<<< HEAD
A compiler for the **MicroJava** programming language, developed as a project for **Compilers 1 (13E114PP1 / 13S114PP1)** at the School of Electrical Engineering, University of Belgrade.
=======
A compiler for the **MicroJava** programming language, developed as a project for **Program Compilers 1 ** at the School of Electrical Engineering, University of Belgrade.
>>>>>>> b0732f128514ae4494c0bd2ce332df001e7c6375

The project translates syntactically and semantically valid MicroJava programs into **MicroJava bytecode** (`.obj` files) that run on the **MicroJava Virtual Machine (MJVM)**.

## Contents

- [About the Project](#about-the-project)
- [Implemented Phases](#implemented-phases)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Build](#build)
- [Running](#running)
- [Testing](#testing)

---

## About the Project

MicroJava is a simplified object-oriented language similar to Java. The compiler consists of four phases:

| Phase | Tool / Class | Input | Output |
|-------|--------------|-------|--------|
| Lexical analysis | JFlex (`spec/mjlexer.flex`) → `Yylex` | `.mj` source code | Tokens |
| Syntax analysis | AST-CUP (`spec/mjparser.cup`) → `MJParser` | Tokens | Abstract syntax tree (AST) |
| Semantic analysis | `SemanticAnalyzer` | AST | Symbol table + context condition checks |
| Code generation | `CodeGenerator` | AST + symbol table | `.obj` bytecode file |

Processing flow in the main program (`Compiler`):

1. Parse the source file and print the AST (log)
2. Initialize the symbol table (`Tab.init()`)
3. Run the semantic pass (`SemanticAnalyzer`)
4. Print the symbol table (`Tab.dump()`)
5. Generate code (`CodeGenerator`) — only if there are no syntax or semantic errors

---

## Implemented Phases

### I — Lexical Analysis

- Specification: `spec/mjlexer.flex`
- Generated class: `src/rs/ac/bg/etf/pp1/Yylex.java`
- Recognizes: identifiers, constants (`int`, `char`, `bool`), keywords, operators, comments (`//`)
- Skips whitespace (`\t`, `\r\n`, space, `\b`, `\f`)
- On a lexical error, prints the unrecognized character sequence, line number, and column, then continues processing

### II — Syntax Analysis

- Grammar: `spec/mjparser.cup`
- Generated files: `spec/mjparser_astbuild.cup`, `src/rs/ac/bg/etf/pp1/MJParser.java`, AST classes in `src/rs/ac/bg/etf/pp1/ast/`
- LALR(1) parser using the AST-CUP generator (`cup_v10k.jar`)
- Error recovery:
  - global variable declaration — skip until `;` or `,`
  - assignment statement — skip until `;`
  - formal parameter declaration — skip until `,` or `)`

### III — Semantic Analysis

- Class: `src/rs/ac/bg/etf/pp1/SemanticAnalyzer.java`
- AST traversal via `VisitorAdapter`
- Integration with the symbol table library (`symboltable-1.jar`)
- Checks declarations, types, assignment compatibility, method calls, array access, and enum usage
- Symbol usage output format: `Pretraga na <line>(<name>), nadjeno <Obj>`

### IV — Code Generation

- Class: `src/rs/ac/bg/etf/pp1/CodeGenerator.java`
- Uses `rs.etf.pp1.mj.runtime.Code` from `mj-runtime-1.1.jar`
- Produces `.obj` files for MJVM
- Supports: global/local variables, constants, enums, arrays, arithmetic, relational operators, ternary operator, `read`/`print`, `return`, global method calls, built-in methods `ord`, `chr`, `len`

---

## Project Structure

```
MJCompiler/
├── spec/
│   ├── mjlexer.flex              # JFlex lexer specification
│   ├── mjparser.cup              # AST-CUP grammar
│   └── mjparser_astbuild.cup     # Generated CUP specification (AST build)
├── src/rs/ac/bg/etf/pp1/
│   ├── Yylex.java                # Generated lexer
│   ├── MJParser.java             # Generated parser
│   ├── SemanticAnalyzer.java     # Semantic analysis
│   ├── CodeGenerator.java        # Bytecode generation
│   ├── ast/                      # Generated AST classes
│   └── util/Log4JUtils.java      # Logging utility
├── test/
│   ├── program.mj                # Representative test program
│   ├── modifTaraba.mj            # `#` operator modification test
│   ├── modifPrintArr.mj          # `print(array)` modification test
│   └── rs/ac/bg/etf/pp1/
│       └── Compiler.java         # Main program
├── lib/
│   ├── JFlex.jar
│   ├── cup_v10k.jar              # AST-CUP generator
│   ├── symboltable-1.jar         # Symbol table
│   ├── mj-runtime-1.1.jar        # Code, Run, disasm
│   └── log4j-1.2.17.jar
├── config/log4j.xml              # Logging configuration
├── bin/                          # Compiled .class files
└── logs/                         # Log files
```

---

## Prerequisites

- **JDK 1.8** (Java 8) — required by the course specification
- **Eclipse IDE** (recommended; the project includes `.project` and `.classpath`)
- JAR libraries in `lib/`

---

## Build

### Eclipse

1. Open the project: **File → Open Projects from File System**
2. Ensure the JRE is set to **Java 8**
3. **Project → Build Project** (automatic build)

### Command Line

#### 1. Generate the lexer (JFlex)

```bash
java -jar lib/JFlex.jar -d src/rs/ac/bg/etf/pp1 spec/mjlexer.flex
```

#### 2. Generate the parser and AST classes (AST-CUP)

```bash
# Step 1: generates AST classes and mjparser_astbuild.cup
java -jar lib/cup_v10k.jar -destdir src/rs/ac/bg/etf/pp1/ast -ast -expect 0 spec/mjparser.cup

# Step 2: generates MJParser.java and sym.java
java -jar lib/cup_v10k.jar -destdir src/rs/ac/bg/etf/pp1 -expect 0 -parser MJParser spec/mjparser_astbuild.cup
```

> **Note:** Run AST-CUP commands from the project root. Exact syntax may depend on the version of `cup_v10k.jar`.

#### 3. Compile Java sources

**Windows (PowerShell):**

```powershell
javac -encoding UTF-8 -cp "lib/*;bin" -d bin -sourcepath "src;test;config" src/rs/ac/bg/etf/pp1/*.java src/rs/ac/bg/etf/pp1/ast/*.java src/rs/ac/bg/etf/pp1/util/*.java test/rs/ac/bg/etf/pp1/Compiler.java
```

**Linux/macOS:**

```bash
javac -encoding UTF-8 -cp "lib/*:bin" -d bin -sourcepath "src:test:config" \
  src/rs/ac/bg/etf/pp1/*.java \
  src/rs/ac/bg/etf/pp1/ast/*.java \
  src/rs/ac/bg/etf/pp1/util/*.java \
  test/rs/ac/bg/etf/pp1/Compiler.java
```

---

## Running

### As specified by the project requirements

```bash
java -cp "bin;lib/*" rs.ac.bg.etf.pp1.Compiler <input.mj> <output.obj>
```

Example:

```bash
java -cp "bin;lib/*" rs.ac.bg.etf.pp1.Compiler test/program.mj test/program.obj
```

> **Note:** The current `Compiler.java` uses hardcoded paths (`test/modifTaraba.mj`, `test/program.obj`). For submission, command-line arguments should be passed as specified.

### Running generated bytecode (MJVM)

```bash
java -cp lib/mj-runtime-1.1.jar rs.etf.pp1.mj.runtime.Run test/program.obj
```

To provide program input (e.g. for `read`), redirect stdin:

```bash
java -cp lib/mj-runtime-1.1.jar rs.etf.pp1.mj.runtime.Run test/program.obj < test/inputs.txt
```

### Disassembling an `.obj` file

```bash
java -cp lib/mj-runtime-1.1.jar rs.etf.pp1.mj.runtime.disasm test/program.obj
```

### Logging

- Console: standard output
- File: `logs/mj-test.log` (configured in `config/log4j.xml`)
- Syntax errors: log file (via log4j)

---

## Testing

Test files are located in the `test/` folder with the `.mj` extension.

| File | Description |
|------|-------------|
| `program.mj` | Constants, enums, arrays, arithmetic, `read`/`print`, ternary operator |
| `modifTaraba.mj` | `#` operator for counting array elements |
| `modifPrintArr.mj` | Printing an entire array via `print(arr)` |

### Running a test with captured output

```bash
java -cp "bin;lib/*" rs.ac.bg.etf.pp1.Compiler test/program.mj test/program.obj > test/program.out 2> test/program.err
java -cp lib/mj-runtime-1.1.jar rs.etf.pp1.mj.runtime.Run test/program.obj >> test/program.out
```

The `test/` folder should contain:

- input `.mj` files
- corresponding `.out` (standard output) and `.err` (error output) files
