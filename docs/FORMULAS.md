# Engineering formula reference

Generated from `engine/Formulas.kt` (do not edit by hand). Every equation can be solved for **any** of its
variables. Enter the known values in the units you like; the unknown is returned in the unit you pick.

**25 formulas.** Constants used: g = 9.80665 m/s², R = 8.31446261815324 J/(mol·K).


## Electrical

### Ohm’s law
`V = I × R`

| Symbol | Meaning | Units offered |
|---|---|---|
| V | Voltage | Voltage |
| I | Current | Current |
| R | Resistance | Resistance |

### Electric power (V·I)
`P = V × I`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Power | Power |
| V | Voltage | Voltage |
| I | Current | Current |

### Power from current
`P = I² × R`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Power | Power |
| I | Current | Current |
| R | Resistance | Resistance |

### Power from voltage
`P = V² ÷ R`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Power | Power |
| V | Voltage | Voltage |
| R | Resistance | Resistance |

### Resistors in series (2)
`Rt = R1 + R2`

| Symbol | Meaning | Units offered |
|---|---|---|
| Rt | Total | Resistance |
| R1 | Resistor 1 | Resistance |
| R2 | Resistor 2 | Resistance |

### Resistors in parallel (2)
`Rt = R1 × R2 ÷ (R1 + R2)`

| Symbol | Meaning | Units offered |
|---|---|---|
| Rt | Total | Resistance |
| R1 | Resistor 1 | Resistance |
| R2 | Resistor 2 | Resistance |

### Voltage divider
`Vout = Vin × R2 ÷ (R1 + R2)`

| Symbol | Meaning | Units offered |
|---|---|---|
| Vout | Output | Voltage |
| Vin | Input | Voltage |
| R1 | Upper resistor | Resistance |
| R2 | Lower resistor | Resistance |

### RC time constant
`τ = R × C`

| Symbol | Meaning | Units offered |
|---|---|---|
| τ | Time constant | Time |
| R | Resistance | Resistance |
| C | Capacitance | Capacitance |

### Capacitor energy
`E = ½ × C × V²`

| Symbol | Meaning | Units offered |
|---|---|---|
| E | Energy | Energy |
| C | Capacitance | Capacitance |
| V | Voltage | Voltage |

### Capacitive reactance
`Xc = 1 ÷ (2π × f × C)`

| Symbol | Meaning | Units offered |
|---|---|---|
| Xc | Reactance | Resistance |
| f | Frequency | Frequency |
| C | Capacitance | Capacitance |

### Inductive reactance
`XL = 2π × f × L`

| Symbol | Meaning | Units offered |
|---|---|---|
| XL | Reactance | Resistance |
| f | Frequency | Frequency |
| L | Inductance | Inductance |


## Mechanical

### Newton’s second law
`F = m × a`

| Symbol | Meaning | Units offered |
|---|---|---|
| F | Force | Force |
| m | Mass | Mass |
| a | Acceleration | Acceleration |

### Direct stress
`σ = F ÷ A`

| Symbol | Meaning | Units offered |
|---|---|---|
| σ | Stress | Pressure |
| F | Force | Force |
| A | Area | Area |

### Torque
`T = F × r`

| Symbol | Meaning | Units offered |
|---|---|---|
| T | Torque | Torque |
| F | Force | Force |
| r | Lever arm | Length |

### Rotational power
`P = T × ω`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Power | Power |
| T | Torque | Torque |
| ω | Angular speed | Angular speed |

### Kinetic energy
`E = ½ × m × v²`

| Symbol | Meaning | Units offered |
|---|---|---|
| E | Energy | Energy |
| m | Mass | Mass |
| v | Speed | Speed |

### Spring (Hooke’s law)
`F = k × x`

| Symbol | Meaning | Units offered |
|---|---|---|
| F | Force | Force |
| k | Stiffness | Stiffness |
| x | Deflection | Length |

### Beam deflection (centre load)
`δ = F × L³ ÷ (48 × E × I)`

| Symbol | Meaning | Units offered |
|---|---|---|
| δ | Max deflection | Length |
| F | Load | Force |
| L | Span | Length |
| E | Young’s modulus | Pressure |
| I | Second moment | Second moment of area |

### Bending stress
`σ = M × c ÷ I`

| Symbol | Meaning | Units offered |
|---|---|---|
| σ | Stress | Pressure |
| M | Moment | Torque |
| c | Distance to axis | Length |
| I | Second moment | Second moment of area |

### Rectangle second moment
`I = b × h³ ÷ 12`

| Symbol | Meaning | Units offered |
|---|---|---|
| I | Second moment | Second moment of area |
| b | Width | Length |
| h | Height | Length |


## Fluids & Thermal

### Hydrostatic pressure
`P = ρ × g × h`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Pressure | Pressure |
| ρ | Density | Density |
| h | Depth | Length |

### Ideal gas law
`P × V = n × R × T`

| Symbol | Meaning | Units offered |
|---|---|---|
| P | Pressure | Pressure |
| V | Volume | Volume |
| n | Amount | Amount |
| T | Temperature | Temperature |

### Heat energy
`Q = m × c × ΔT`

| Symbol | Meaning | Units offered |
|---|---|---|
| Q | Heat | Energy |
| m | Mass | Mass |
| c | Specific heat | Specific heat |
| ΔT | Temp. change | Temperature difference |

### Volume flow rate
`Q = A × v`

| Symbol | Meaning | Units offered |
|---|---|---|
| Q | Flow rate | Volume flow |
| A | Area | Area |
| v | Velocity | Speed |

### Reynolds number
`Re = ρ × v × D ÷ μ`

| Symbol | Meaning | Units offered |
|---|---|---|
| Re | Reynolds number | dimensionless |
| ρ | Density | Density |
| v | Velocity | Speed |
| D | Diameter | Length |
| μ | Dynamic viscosity | Dynamic viscosity |
