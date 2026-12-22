SMASH RANDOMIZER - STARTER PROJECT

WHAT THIS PROJECT DOES
- Reads roster.txt.
- Groups character entries by player name.
- Picks one character per player using weighted random selection.
- Displays a desktop window with each player's current character and nickname.
- Animates through that player's characters before showing the selected character.

REQUIREMENTS
- Install a Java Development Kit (JDK), preferably Java 17 or newer.
- In VS Code, install the "Extension Pack for Java" extension.

OPEN AND RUN IN VS CODE
1. Extract this whole folder somewhere convenient.
2. In VS Code, choose File > Open Folder and select the SmashRandomizerStarter folder.
4. Edit roster.txt to add your players and characters.
5. Open SmashRandomizer.java.
6. Click the Run button above the main method, or use the Java Run command in VS Code.

ROSTER FILE FORMAT
Each non-empty line uses five fields separated by the | character:
Player name|Character name|Image filename|Weight|Nickname

Example:
Player 1|Mario|mario.png|5|The Plumber
Player 1|Kirby|kirby.png|3|Pink Puffball
Player 2|Pikachu|pikachu.png|3|Pika

- Use the same exact player name to put multiple characters under one player.
- Weight must be a positive whole number (1, 2, 3, etc.).
- Lines beginning with # are comments and are ignored.
- Do not put the | character inside a field.
- Image filenames must match the PNG files in assets exactly.

For example, if roster.txt says:
Player 1|Mario|mario.png|5|The Plumber
then the image must be:
SmashRandomizerStarter/assets/mario.png

If an image is missing, the program still runs and shows a message on that player's card.

WEIGHTS
Weights are relative chances, not percentages. If a player has two entries with weights 1 and 3, the second entry is three times as likely to be selected.

After editing roster.txt while the program is running, save the new file then click RELOAD ROSTER.

NOTE
Run the project from the SmashRandomizerStarter folder so Java can find roster.txt and assets using the relative paths in the program.
