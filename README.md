# Multi-Client Social Hub

## Features:

<b>Multi-Client TCP Server Hosting</b> - TCP server that can host a set number of players<br>
<b>Join Queue</b> - places new users into queue when server is full<br>
<b>Player List & Name Changing</b> - allows users to access player list and modify their usernames<br>
<b>Public Chat</b> - users can send messages to all users on the server<br>
<b>Multiplayer Maze Exploration</b> - allows players to explore a randomized maze together<br>
<b>1v1 TicTacToe Games</b> - allows players to create and join TicTacToe games<br>

## How To Run

### Server:
Compile: make OR javac -g Server.java Maze.java Node.java TicTacToe.java<br>
Run: java Server < size > (size = maximum player count)

### Client:
Compile: make OR javac -g Game.java<br>
Run: java Game

### Viable Commands:
<b>Main commands:</b><br>
setName < name > - changes the player's username<br>
chat < input... > - sends a message to the chat<br>
getName - gets the player's username<br>
getNameList - gets the player list<br>
getChat - gets the chat history<br>
help - gets all possible commands<br>
exit - exits the program<br>

<b>Mode commands:</b><br>
menu - returns to the main menu (not active in menu)<br>
maze - sends the player to the maze gamemode (only in menu)<br>
TicTacToe - sends the player to the TicTacToe gamemode (only in menu)<br>

<b>Maze commands (only active in maze):</b><br>
getMaze - gets the maze<br>
spawn < char > < x > < y > - spawns the player at the x and y coords using the inputted char<br>
despawn - removes the player from the maze<br>
move < up, down, left, right > - moves the player in a direction<br>

<b>TicTacToe commands (only active in TicTacToe):</b><br>
getBoards - gets the board list (not active in game)<br>
makeBoard < name > - makes a new board (not active in game)<br>
joinBoard < name > - joins an active board (not active in game)<br>
place < location 1-9 > - places a piece onto the board (only active in game)