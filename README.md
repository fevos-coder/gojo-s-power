# Hollow Power (Fabric 1.20.1)

H chaple: character haoa te uthe jay -> bam hat e RED, dan hat e PURPLE power -> duita merge hoy ->
chure dey -> jekhane lage sekhan theke 200 block radius er sob kisu destroy (expanding shockwave).
Camera automatic cinematic shot e chole jay.

## Build (PC te)
1. Java 17 (ba tar upore) install koro.
2. Ei folder e terminal khulo:
   - Windows:  gradlew.bat build
   - Mac/Linux: ./gradlew build
3. `build/libs/hollowpower-1.0.0.jar` ta paba (sources.jar na).

## Run
- Minecraft 1.20.1 + Fabric Loader + Fabric API (1.20.1) install koro.
- Jar ta `.minecraft/mods` e rakho.
- Game e H chapo. Cinematic cholar somoy abar H chaple camera skip hoy.
- Key change korte: Options > Controls > Key Binds > Hollow Power.

## Settings
`src/main/java/com/hollowpower/HollowConfig.java` -- RADIUS, speed, timing, bedrock destroy ache kina.
Change korle abar build korte hobe.

## Note
- RADIUS 200 mane kotishon block. Wave dhire dhire bahire jay, bhari PC lage (4GB+ RAM dio game ke).
  Lag hole RADIUS 100 ba 64 koro.
- Sudhu loaded chunk er block vange.
- Creative mode / spectator player der mare na. Caster ta ke slow-falling + resistance dey.
- Eta single/multiplayer dui jaygay e kaj kore (server ey mod thakte hobe, client eo).
