all: server game

server: Server.java
	javac -g Server.java Node.java Maze.java TicTacToe.java

game: Game.java
	javac -g Game.java

clean:
	rm -f *.class

rebuild:
	$(MAKE) clean
	$(MAKE) all