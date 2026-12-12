all: server game

server: Server.java
	javac -g Server.java Node.java Maze.java

game: Game.java
	javac -g Game.java Node.java Maze.java

clean:
	rm -f *.class

rebuild:
	$(MAKE) clean
	$(MAKE) all