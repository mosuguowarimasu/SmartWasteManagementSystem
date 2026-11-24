1. Install the following before opening the project:


JDK, ver. 25 or newer
IntelliJ IDEA, Any recent version
Git
Docker Desktop

2. Opening the project in IntelliJ IDEA

1. Clone the repository:
   - In IntelliJ: **File > New > Project from Version Control**, paste the repository URL and click **Clone**.
   - Or in a terminal: `git clone <repository-url>`
2. Open the folder that contains `pom.xml` (the project root). IntelliJ should detect it as a Maven project automatically. If it does not, right-click `pom.xml` and choose **Add as Maven Project**.
3. Wait for the dependencies to download. If nothing happens, open the **Maven** panel on the right and click **Reload All Maven Projects**.
4. Check the JDK: **File > Project Structure > Project**. The SDK must be JDK 25 or newer and the language level must be 25.

3. Running the application

### Server

1. Open `src/main/java/com/wms/server/ServerMain.java`.
2. Run
3. The console should print: `SWMS server started on port 8080`.

### Client

1. Make sure the server is running.
2. Open `src/main/java/com/wms/client/ClientMain.java` and run it.


4. Running the server with Docker

Docker Desktop must be running. From the project root (the folder containing the `Dockerfile`):

```
docker build -t wms-server .
docker run -p 8080:8080 wms-server
```

The server is then available on `http://localhost:8080`. You can run the client from IntelliJ as described above. Stop the container with `Ctrl+C`.


Everytime before writing code:

```
git checkout main
git pull
git checkout -b feature/<short-description>
git add .
git commit -m "Describe the change"
git push -u origin feature/<short-description>
```
