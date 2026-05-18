ClubConnect is a university-oriented desktop application that connects students with campus clubs and activities.
It enables admins, club leaders, and members to manage clubs, budgets, events, discussions, and notifications  all through a modern graphical interface.


KEY FEATURES

Role	        |              Features        
=================================================================================================== 
              |
 Admin	     |    Manage users, clubs, budgets, and events. Approve or reject club registrations.
 Club Leader  |    Create and manage club events, discussions, and send notifications to members.
 Member	     |    Join clubs, view events, participate in discussions, and receive updates.
 System-wide  |    Notifications, event scheduling, discussion forums, and reporting.


SYSTEM ARCHITECTURE

 ClubConnect/
├── src/
│   ├── clubconnect/
│   │   ├── App.java                  Entry point
│   │   ├── db/DBManager.java         Database initialization & connection
│   │   ├── dao/                      Data access layer (BudgetDAO, ClubDAO, etc.)
│   │   ├── model/                    POJOs (User, Club, Event, Notification, etc.)
│   │   ├── ui/                       Swing UI components (LoginFrame, Dashboards)
│   │   ├── session/UserSession.java  Logged-in user tracking
│   │   └── util/EmailService.java    Email notifications
├── sql/schema.sql                    Full MySQL schema
├── libs/                             External JARs (see below)
└──  README.md
 

TECHNOLOGY STACK

 Layer            | Technology                                           
 ---------------- | ---------------------------------------------------- 
 UI               | Java Swing                                           
 Database         | MySQL / MariaDB                                      
 ORM / DAO        | JDBC                                                 
 Password Hashing | [jBCrypt](https://www.mindrot.org/projects/jBCrypt/) 
 Charts / Reports | [JFreeChart](https://www.jfree.org/jfreechart/)      
 Email            | JavaMail / Jakarta Mail                              
              |

REQUIREMENTS


 Component    | Version / Notes                            
 ------------ | ------------------------------------------ 
 JDK          | 17 or later                                
 MySQL Server | 8.0+                                       
 JARs         | Place in libs/ folder:                   
              |  `mysql-connector-java-8.x.x.jar`         
              |  `jbcrypt-0.4.jar`                        
              |  `jfreechart-1.5.x.jar`                   
              |  `jcommon-1.0.x.jar`     
              |  `jakarta.mail.jar`  


DATABASE SETUP

SOURCE ./sql/schema.sql; 

This creates all tables and relationships under the  DB name (e.g. Relebohile12345678).


COMPILATION AND RUN INSTRUCTIONS 


DATABASE SCHEMA OVERVIEW

   Table         | Description                                        
   --------------| -------------------------------------------------- 
   users         | Stores user accounts with role and password hash.  
   clubs         | Club information including leader and description. 
   events        | Scheduled events linked to clubs.                  
   budgets       | Club budgets and spending records.                 
   discussions   | Posts and replies for members and leaders.         
   notifications | System and club announcements.                     
   rooms`        | Venue reservations for events.                     


 SECURITY FEATURES

 Passwords hashed with BCrypt.

Role-based access control (Admin, Leader, Member).

SQL prepared statements to prevent injection.

Controlled email sending to verified members only.




Developed by: Relebohile 'Mopa
Course: C7-JAV-11 - Programming Using Java
Institution: BothoUniversity



