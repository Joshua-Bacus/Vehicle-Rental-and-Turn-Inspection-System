VeloRent - JavaFX
1. IntelliJ: File > Open > select the VeloRent folder (pom.xml) > "Open as Project". Needs JDK 17+.
2. Wait for Maven to import, then run:  Maven tab > Plugins > javafx > javafx:run
   (or in terminal: mvn javafx:run)
3. Optional: put your car picture at src/main/resources/images/cars.png (it shows at the bottom of the blue panel).

Local MySQL authentication (XAMPP)
1. Start Apache (optional) and MySQL in XAMPP.
2. Open phpMyAdmin, choose Import, and import database/database.sql.
3. Run with Maven (JavaFX): mvn javafx:run
   Default connection: localhost:3306, database velorent, user root, blank password.
   Override if needed with JVM properties: -Dvelorent.db.url=jdbc:mysql://localhost:3306/velorent -Dvelorent.db.user=root -Dvelorent.db.password=...

Seed logins:
  admin / Admin@12345
  inspector / Inspect@12345
Change these credentials after first use. New registrations are always assigned the user role.

The application creates or migrates the vehicles, rentals, rental_requests, and vehicle_reports tables in the same velorent database. Customers can request a vehicle and the admin sets the daily price before approving or declining it. Vehicle availability, seat capacity, rental requests, and vehicle problem reports are stored in MySQL. The admin dashboard polls for new requests and reports; notification and sound preferences are saved locally per account. Normal customer accounts do not receive notification sounds.

Source layout (feature slices with MVP roles):
  com.velorent.app       Application entry point and scene navigation
  com.velorent.auth      Authentication views, presenter, service, and account model
  com.velorent.dashboard Dashboard view and presenter
  com.velorent.vehicles  Vehicle/rental views, presenters, models, and repositories
  com.velorent.rentals   Customer rental helper, rental requests, and admin rental workflow
  com.velorent.support   Vehicle problem reports
  com.velorent.settings Settings view and presenter
  com.velorent.shared    Shared UI components, navigation, and theme support
