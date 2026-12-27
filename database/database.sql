-- MySQL dump 10.13  Distrib 26.10.0, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: smart_engineering_roadmap
-- ------------------------------------------------------
-- Server version	26.10.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=1 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `branch_semester_subjects`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `branch_semester_subjects` (
  `subject_id` int NOT NULL AUTO_INCREMENT,
  `branch_id` int NOT NULL,
  `semester_id` int NOT NULL,
  `subject_code` varchar(30) NOT NULL,
  `subject_name` varchar(150) NOT NULL,
  `credits` decimal(3,1) DEFAULT '0.0',
  `description` text,
  PRIMARY KEY (`subject_id`),
  UNIQUE KEY `branch_id` (`branch_id`,`semester_id`,`subject_code`),
  KEY `semester_id` (`semester_id`),
  CONSTRAINT `branch_semester_subjects_ibfk_1` FOREIGN KEY (`branch_id`) REFERENCES `branches` (`branch_id`),
  CONSTRAINT `branch_semester_subjects_ibfk_2` FOREIGN KEY (`semester_id`) REFERENCES `semesters` (`semester_id`)
) ENGINE=InnoDB AUTO_INCREMENT=138 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `branch_semester_subjects`
--

LOCK TABLES `branch_semester_subjects` WRITE;
/*!40000 ALTER TABLE `branch_semester_subjects` DISABLE KEYS */;
INSERT INTO `branch_semester_subjects` VALUES (1,11,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(2,11,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(3,11,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(4,11,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(5,11,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(6,11,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(7,11,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(8,11,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(9,7,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(10,7,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(11,7,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(12,7,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(13,7,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(14,7,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(15,7,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(16,7,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(17,10,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(18,10,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(19,10,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(20,10,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(21,10,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(22,10,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(23,10,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(24,10,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(25,9,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(26,9,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(27,9,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(28,9,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(29,9,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(30,9,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(31,9,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(32,9,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(33,6,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(34,6,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(35,6,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(36,6,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(37,6,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(38,6,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(39,6,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(40,6,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(41,1,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(42,1,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(43,1,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(44,1,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(45,1,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(46,1,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(47,1,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(48,1,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(49,8,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(50,8,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(51,8,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(52,8,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(53,8,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(54,8,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(55,8,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(56,8,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(57,3,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(58,3,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(59,3,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(60,3,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(61,3,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(62,3,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(63,3,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(64,3,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(65,4,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(66,4,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(67,4,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(68,4,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(69,4,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(70,4,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(71,4,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(72,4,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(73,12,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(74,12,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(75,12,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(76,12,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(77,12,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(78,12,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(79,12,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(80,12,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(81,2,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(82,2,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(83,2,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(84,2,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(85,2,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(86,2,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(87,2,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(88,2,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(89,5,1,'ENG-ENV','Environmental Studies',2.0,'Illustrative environmental engineering and sustainability subject.'),(90,5,1,'ENG-WORK','Engineering Workshop',2.0,'Illustrative workshop and practical skills subject.'),(91,5,1,'ENG-MECH','Engineering Mechanics',3.0,'Illustrative introductory mechanics subject.'),(92,5,1,'ENG-ELECT','Basic Electrical Engineering',3.0,'Illustrative introductory electrical engineering subject.'),(93,5,1,'ENG-PS','Problem Solving and Programming',3.0,'Introductory programming and problem-solving subject.'),(94,5,1,'ENG-CHEM','Engineering Chemistry',3.0,'Illustrative engineering chemistry subject.'),(95,5,1,'ENG-PHY','Engineering Physics',3.0,'Illustrative engineering physics subject.'),(96,5,1,'ENG-MATH1','Engineering Mathematics I',4.0,'Illustrative first-year engineering mathematics subject.'),(128,1,3,'CSE-301','Data Structures',4.0,'Illustrative CSE semester subject.'),(129,1,3,'CSE-302','Database Management Systems',4.0,'Illustrative database management subject.'),(130,3,3,'ECE-301','Digital Electronics',4.0,'Illustrative digital electronics subject.'),(131,3,3,'ECE-302','Electronic Devices',3.0,'Illustrative electronics subject.'),(132,5,3,'MECH-301','Thermodynamics',4.0,'Illustrative mechanical engineering subject.'),(133,5,3,'MECH-302','Manufacturing Processes',3.0,'Illustrative manufacturing subject.'),(134,6,3,'CIVIL-301','Structural Analysis',4.0,'Illustrative structural engineering subject.'),(135,6,3,'CIVIL-302','Geotechnical Engineering',3.0,'Illustrative geotechnical subject.'),(136,4,3,'EEE-301','Electrical Machines',4.0,'Illustrative electrical engineering subject.'),(137,4,3,'EEE-302','Power Systems',3.0,'Illustrative power engineering subject.') ON DUPLICATE KEY UPDATE `subject_id` = `subject_id`;
/*!40000 ALTER TABLE `branch_semester_subjects` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `branches`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `branches` (
  `branch_id` int NOT NULL AUTO_INCREMENT,
  `branch_name` varchar(100) NOT NULL,
  `branch_code` varchar(20) NOT NULL,
  PRIMARY KEY (`branch_id`),
  UNIQUE KEY `branch_code` (`branch_code`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `branches`
--

LOCK TABLES `branches` WRITE;
/*!40000 ALTER TABLE `branches` DISABLE KEYS */;
INSERT INTO `branches` VALUES (1,'Computer Science and Engineering','CSE'),(2,'Information Technology','IT'),(3,'Electronics and Communication Engineering','ECE'),(4,'Electrical and Electronics Engineering','EEE'),(5,'Mechanical Engineering','MECH'),(6,'Civil Engineering','CIVIL'),(7,'Artificial Intelligence and Data Science','AIDS'),(8,'Computer Science and Engineering - AI','CSEAI'),(9,'Chemical Engineering','CHE'),(10,'Biotechnology','BIOTECH'),(11,'Aerospace Engineering','AERO'),(12,'Instrumentation Engineering','INSTRU') ON DUPLICATE KEY UPDATE `branch_id` = `branch_id`;
/*!40000 ALTER TABLE `branches` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `careers`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `careers` (
  `career_id` int NOT NULL AUTO_INCREMENT,
  `career_name` varchar(100) NOT NULL,
  `description` text,
  PRIMARY KEY (`career_id`)
) ENGINE=InnoDB AUTO_INCREMENT=324 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `careers`
--

LOCK TABLES `careers` WRITE;
/*!40000 ALTER TABLE `careers` DISABLE KEYS */;
INSERT INTO `careers` VALUES (1,'Software Developer','Build, test and maintain software applications.'),(2,'Web Developer','Develop websites and web applications.'),(3,'Data Analyst','Analyze datasets and create insights, reports and visualizations.'),(4,'Data Engineer','Build data pipelines, storage systems and data infrastructure.'),(5,'AI / ML Engineer','Develop machine learning and AI-based applications.'),(6,'Cybersecurity Analyst','Analyze security threats, vulnerabilities and defensive systems.'),(7,'Cloud Engineer','Build, deploy and maintain cloud-based infrastructure.'),(8,'DevOps Engineer','Automate software delivery, deployment and infrastructure.'),(9,'Embedded Systems Engineer','Develop embedded software and hardware-integrated systems.'),(10,'Electronics Design Engineer','Design and test electronic circuits and systems.'),(11,'Mechanical Design Engineer','Design and develop mechanical systems and components.'),(12,'CAD Engineer','Develop engineering models, drawings and design documentation.'),(13,'Civil Design Engineer','Develop civil, structural and infrastructure designs.'),(14,'Electrical Design Engineer','Design electrical systems and related engineering solutions.'),(15,'Robotics Engineer','Develop robotics, automation and control systems.'),(16,'VLSI Design Engineer','Design and develop semiconductor and digital integrated circuits.'),(32,'Software Engineer','Software Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(33,'Backend Developer','Backend Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(34,'Frontend Developer','Frontend Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(35,'Full-Stack Developer','Full-Stack Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(36,'Mobile App Developer','Mobile App Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(37,'Web Developer','Web Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(38,'Cloud Engineer','Cloud Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(39,'DevOps Engineer','DevOps Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(40,'Site Reliability Engineer','Site Reliability Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(41,'Platform Engineer','Platform Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(42,'Data Engineer','Data Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(43,'Data Scientist','Data Scientist works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(44,'Machine Learning Engineer','Machine Learning Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(45,'AI Engineer','AI Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(46,'Computer Vision Engineer','Computer Vision Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(47,'NLP Engineer','NLP Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(48,'MLOps Engineer','MLOps Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(49,'Data Analyst','Data Analyst works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(50,'Business Intelligence Engineer','Business Intelligence Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(51,'Cybersecurity Engineer','Cybersecurity Engineer protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(52,'Application Security Engineer','Application Security Engineer protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(53,'Cloud Security Engineer','Cloud Security Engineer protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(54,'Network Security Engineer','Network Security Engineer protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(55,'Penetration Tester','Penetration Tester protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(56,'Security Analyst','Security Analyst protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(57,'Security Architect','Security Architect protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(58,'Blockchain Developer','Blockchain Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(59,'Game Developer','Game Developer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(60,'Embedded Software Engineer','Embedded Software Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(61,'Systems Engineer','Systems Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(62,'Solution Architect','Solution Architect performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(63,'Technical Architect','Technical Architect performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(64,'QA Engineer','QA Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(65,'Automation Test Engineer','Automation Test Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(66,'SDET','SDET designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(67,'Database Administrator','Database Administrator designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(68,'IT Support Engineer','IT Support Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(69,'IT Infrastructure Engineer','IT Infrastructure Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(70,'Network Engineer','Network Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(71,'Systems Administrator','Systems Administrator designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(72,'Mechanical Engineer','Mechanical Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(73,'Design Engineer','Design Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(74,'CAD Engineer','CAD Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(75,'CAE Engineer','CAE Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(76,'Simulation Engineer','Simulation Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(77,'Product Design Engineer','Product Design Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(78,'Product Development Engineer','Product Development Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(79,'Manufacturing Engineer','Manufacturing Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(80,'Production Engineer','Production Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(81,'Process Engineer','Process Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(82,'Industrial Engineer','Industrial Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(83,'Quality Engineer','Quality Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(84,'Quality Assurance Engineer','Quality Assurance Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(85,'Reliability Engineer','Reliability Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(86,'Maintenance Engineer','Maintenance Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(87,'Plant Engineer','Plant Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(88,'Tooling Engineer','Tooling Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(89,'Die Design Engineer','Die Design Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(90,'CNC Programmer','CNC Programmer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(91,'Additive Manufacturing Engineer','Additive Manufacturing Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(92,'3D Printing Engineer','3D Printing Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(93,'Robotics Engineer','Robotics Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(94,'Mechatronics Engineer','Mechatronics Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(95,'Automotive Engineer','Automotive Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(96,'Vehicle Dynamics Engineer','Vehicle Dynamics Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(97,'Powertrain Engineer','Powertrain Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(98,'Chassis Engineer','Chassis Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(99,'NVH Engineer','NVH Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(100,'HVAC Engineer','HVAC Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(101,'Thermal Engineer','Thermal Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(102,'Piping Engineer','Piping Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(103,'Pressure Vessel Engineer','Pressure Vessel Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(104,'Packaging Engineer','Packaging Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(105,'Supply Chain Engineer','Supply Chain Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(106,'Operations Engineer','Operations Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(107,'Lean Manufacturing Engineer','Lean Manufacturing Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(108,'Six Sigma Engineer','Six Sigma Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(109,'Electrical Engineer','Electrical Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(110,'Electronics Engineer','Electronics Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(111,'Electronics and Communication Engineer','Electronics and Communication Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(112,'Power Systems Engineer','Power Systems Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(113,'Transmission and Distribution Engineer','Transmission and Distribution Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(114,'Grid Integration Engineer','Grid Integration Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(115,'Renewable Energy Engineer','Renewable Energy Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(116,'Solar Engineer','Solar Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(117,'Wind Energy Engineer','Wind Energy Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(118,'Battery Engineer','Battery Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(119,'EV Powertrain Engineer','EV Powertrain Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(120,'Control Systems Engineer','Control Systems Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(121,'Automation Engineer','Automation Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(122,'Instrumentation Engineer','Instrumentation Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(123,'SCADA Engineer','SCADA Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(124,'PLC/SCADA Engineer','PLC/SCADA Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(125,'Embedded Systems Engineer','Embedded Systems Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(126,'Firmware Engineer','Firmware Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(127,'IoT Engineer','IoT Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(128,'VLSI Design Engineer','VLSI Design Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(129,'Physical Design Engineer','Physical Design Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(130,'Design Verification Engineer','Design Verification Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(131,'FPGA Engineer','FPGA Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(132,'ASIC Engineer','ASIC Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(133,'Chip Design Engineer','Chip Design Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(134,'Semiconductor Process Engineer','Semiconductor Process Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(135,'PCB Design Engineer','PCB Design Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(136,'RF Engineer','RF Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(137,'Antenna Engineer','Antenna Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(138,'Signal Processing Engineer','Signal Processing Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(139,'Telecom Engineer','Telecom Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(140,'Network Planning Engineer','Network Planning Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(141,'Optical Communication Engineer','Optical Communication Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(142,'Hardware Design Engineer','Hardware Design Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(143,'Hardware Validation Engineer','Hardware Validation Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(144,'Test Engineer','Test Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(145,'Semiconductor Packaging Engineer','Semiconductor Packaging Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(146,'Civil Engineer','Civil Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(147,'Structural Engineer','Structural Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(148,'Site Engineer','Site Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(149,'Construction Engineer','Construction Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(150,'Project Engineer','Project Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(151,'Project Manager','Project Manager performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(152,'Construction Manager','Construction Manager plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(153,'Quantity Surveyor','Quantity Surveyor plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(154,'Estimation Engineer','Estimation Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(155,'Planning Engineer','Planning Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(156,'BIM Engineer','BIM Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(157,'Geotechnical Engineer','Geotechnical Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(158,'Foundation Engineer','Foundation Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(159,'Transportation Engineer','Transportation Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(160,'Highway Engineer','Highway Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(161,'Railway Engineer','Railway Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(162,'Bridge Engineer','Bridge Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(163,'Tunnel Engineer','Tunnel Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(164,'Water Resources Engineer','Water Resources Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(165,'Hydraulic Engineer','Hydraulic Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(166,'Irrigation Engineer','Irrigation Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(167,'Wastewater Engineer','Wastewater Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(168,'Environmental Engineer','Environmental Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(169,'Surveyor','Surveyor plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(170,'GIS Engineer','GIS Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(171,'Urban Planner','Urban Planner plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(172,'Smart City Engineer','Smart City Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(173,'Facility Engineer','Facility Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(174,'Building Services Engineer','Building Services Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(175,'MEP Engineer','MEP Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(176,'Water Supply Engineer','Water Supply Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(177,'Municipal Engineer','Municipal Engineer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(178,'Chemical Engineer','Chemical Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(179,'Process Design Engineer','Process Design Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(180,'Process Safety Engineer','Process Safety Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(181,'Commissioning Engineer','Commissioning Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(182,'Refinery Engineer','Refinery Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(183,'Petroleum Engineer','Petroleum Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(184,'Reservoir Engineer','Reservoir Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(185,'Drilling Engineer','Drilling Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(186,'Production Technologist','Production Technologist develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(187,'Pipeline Engineer','Pipeline Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(188,'Petrochemical Engineer','Petrochemical Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(189,'Polymer Engineer','Polymer Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(190,'Plastics Engineer','Plastics Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(191,'Materials Engineer','Materials Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(192,'Corrosion Engineer','Corrosion Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(193,'Energy Engineer','Energy Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(194,'Energy Analyst','Energy Analyst develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(195,'Energy Storage Engineer','Energy Storage Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(196,'Hydrogen Engineer','Hydrogen Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(197,'Carbon Capture Engineer','Carbon Capture Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(198,'Sustainability Engineer','Sustainability Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(199,'Environmental Compliance Engineer','Environmental Compliance Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(200,'Water Treatment Engineer','Water Treatment Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(201,'Air Quality Engineer','Air Quality Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(202,'Waste Management Engineer','Waste Management Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(203,'HSE Engineer','HSE Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(204,'Safety Engineer','Safety Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(205,'Fire and Safety Engineer','Fire and Safety Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(206,'Climate Resilience Engineer','Climate Resilience Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(207,'Circular Economy Engineer','Circular Economy Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(208,'ESG Engineer','ESG Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(209,'Aerospace Engineer','Aerospace Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(210,'Aeronautical Engineer','Aeronautical Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(211,'Aircraft Design Engineer','Aircraft Design Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(212,'Aerodynamics Engineer','Aerodynamics Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(213,'Propulsion Engineer','Propulsion Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(214,'Avionics Engineer','Avionics Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(215,'Flight Test Engineer','Flight Test Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(216,'Flight Systems Engineer','Flight Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(217,'Structures Engineer','Structures Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(218,'Satellite Systems Engineer','Satellite Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(219,'Spacecraft Systems Engineer','Spacecraft Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(220,'Mission Systems Engineer','Mission Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(221,'Guidance, Navigation and Control Engineer','Guidance, Navigation and Control Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(222,'Radar Engineer','Radar Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(223,'Defence Systems Engineer','Defence Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(224,'Marine Engineer','Marine Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(225,'Naval Architect','Naval Architect designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(226,'Shipbuilding Engineer','Shipbuilding Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(227,'Offshore Engineer','Offshore Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(228,'Subsea Engineer','Subsea Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(229,'Marine Systems Engineer','Marine Systems Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(230,'Port Engineer','Port Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(231,'Airport Engineer','Airport Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(232,'Defence Engineer','Defence Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(233,'Naval Engineer','Naval Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(234,'Space Agency Engineer','Space Agency Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(235,'Drone/UAV Engineer','Drone/UAV Engineer designs, analyzes, tests, operates, or supports aerospace, aviation, maritime, defence, or space systems and technologies.'),(236,'Biomedical Engineer','Biomedical Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(237,'Medical Device Engineer','Medical Device Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(238,'Clinical Engineer','Clinical Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(239,'Hospital Engineer','Hospital Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(240,'Medical Imaging Engineer','Medical Imaging Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(241,'Rehabilitation Engineer','Rehabilitation Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(242,'Prosthetics Engineer','Prosthetics Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(243,'Biomechanical Engineer','Biomechanical Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(244,'Biotechnology Engineer','Biotechnology Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(245,'Bioprocess Engineer','Bioprocess Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(246,'Bioinformatics Engineer','Bioinformatics Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(247,'Genetic Engineer','Genetic Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(248,'Pharmaceutical Engineer','Pharmaceutical Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(249,'Pharmaceutical Production Engineer','Pharmaceutical Production Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(250,'Validation Engineer','Validation Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(251,'Regulatory Affairs Specialist','Regulatory Affairs Specialist applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(252,'Clinical Research Associate','Clinical Research Associate applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(253,'Food Engineer','Food Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(254,'Food Technologist','Food Technologist plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(255,'Food Safety Engineer','Food Safety Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(256,'Dairy Technologist','Dairy Technologist plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(257,'Agricultural Engineer','Agricultural Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(258,'Precision Agriculture Engineer','Precision Agriculture Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(259,'Fisheries Engineer','Fisheries Engineer applies engineering, science, or technology to healthcare, biological, pharmaceutical, food, or agricultural systems, improving processes, products, safety, or outcomes.'),(260,'AI Product Engineer','AI Product Engineer works with data, analytics, algorithms, or intelligent systems to extract insights, build models and pipelines, and support data-driven products and decisions.'),(261,'Autonomous Vehicle Engineer','Autonomous Vehicle Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(262,'Robotics Software Engineer','Robotics Software Engineer designs, develops, tests, maintains, or supports software systems and applications, focusing on functionality, reliability, performance, and user or business requirements.'),(263,'Digital Twin Engineer','Digital Twin Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(264,'Industry 4.0 Engineer','Industry 4.0 Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(265,'Smart Manufacturing Engineer','Smart Manufacturing Engineer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(266,'Cyber-Physical Systems Engineer','Cyber-Physical Systems Engineer protects systems, applications, networks, and information by identifying risks, investigating threats, designing safeguards, and improving security practices.'),(267,'Edge Computing Engineer','Edge Computing Engineer designs, implements, optimizes, or maintains infrastructure and technical systems, ensuring connectivity, scalability, performance, and reliability.'),(268,'Quantum Computing Engineer','Quantum Computing Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(269,'Quantum Hardware Engineer','Quantum Hardware Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(270,'Nanotechnology Engineer','Nanotechnology Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(271,'Nuclear Engineer','Nuclear Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(272,'Radiation Safety Engineer','Radiation Safety Engineer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(273,'Fusion Engineer','Fusion Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(274,'Geospatial Engineer','Geospatial Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(275,'Remote Sensing Engineer','Remote Sensing Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(276,'AR/VR Engineer','AR/VR Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(277,'Digital Health Engineer','Digital Health Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(278,'Wearables Engineer','Wearables Engineer develops, applies, or researches emerging technologies and interdisciplinary systems to solve specialized technical problems and enable new applications.'),(279,'Technical Program Manager','Technical Program Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(280,'Program Manager','Program Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(281,'Engineering Manager','Engineering Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(282,'Product Manager','Product Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(283,'Technical Product Manager','Technical Product Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(284,'Product Owner','Product Owner leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(285,'Business Analyst','Business Analyst leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(286,'Systems Analyst','Systems Analyst leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(287,'Management Consultant','Management Consultant leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(288,'Technology Consultant','Technology Consultant leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(289,'Engineering Consultant','Engineering Consultant leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(290,'Sustainability Consultant','Sustainability Consultant develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(291,'Sales Engineer','Sales Engineer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(292,'Solutions Engineer','Solutions Engineer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(293,'Pre-Sales Engineer','Pre-Sales Engineer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(294,'Technical Account Manager','Technical Account Manager leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(295,'Customer Success Engineer','Customer Success Engineer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(296,'Technical Writer','Technical Writer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(297,'Patent Engineer','Patent Engineer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(298,'Technology Transfer Officer','Technology Transfer Officer leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(299,'Entrepreneur','Entrepreneur leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(300,'Entrepreneur / Startup Founder','Entrepreneur / Startup Founder leads, coordinates, advises on, commercializes, or supports technical products, projects, businesses, customers, or teams, aligning stakeholders and objectives.'),(301,'R&D Engineer','R&D Engineer performs specialized technical work involving design, implementation, analysis, testing, coordination, or improvement of engineering systems and solutions.'),(302,'Research Scientist','Research Scientist conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(303,'Laboratory Engineer','Laboratory Engineer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(304,'Innovation Engineer','Innovation Engineer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(305,'Design Research Engineer','Design Research Engineer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(306,'PhD Researcher','PhD Researcher conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(307,'Postdoctoral Researcher','Postdoctoral Researcher conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(308,'Assistant Professor','Assistant Professor conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(309,'Lecturer','Lecturer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(310,'Professor','Professor conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(311,'Research Associate','Research Associate conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(312,'Scientific Officer','Scientific Officer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(313,'Technical Officer','Technical Officer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(314,'Quality Control Officer','Quality Control Officer develops, designs, improves, manufactures, tests, or maintains mechanical products, equipment, processes, or industrial systems, with attention to performance, quality, safety, and cost.'),(315,'Survey Officer','Survey Officer plans, designs, surveys, manages, constructs, or maintains infrastructure and built-environment projects, considering technical standards, safety, budgets, and sustainability.'),(316,'Environmental Officer','Environmental Officer conducts, supports, teaches, evaluates, or coordinates research, experiments, technical work, education, or specialized professional activities.'),(317,'Safety Officer','Safety Officer develops, operates, assesses, or improves industrial, energy, chemical, or environmental processes, emphasizing efficiency, compliance, safety, resource use, and sustainability.'),(318,'Junior Engineer','Junior Engineer supports engineering projects, public infrastructure, operations, inspections, planning, or technical administration in an organizational or public-sector setting.'),(319,'Executive Engineer','Executive Engineer supports engineering projects, public infrastructure, operations, inspections, planning, or technical administration in an organizational or public-sector setting.'),(320,'Deputy Engineer','Deputy Engineer supports engineering projects, public infrastructure, operations, inspections, planning, or technical administration in an organizational or public-sector setting.'),(321,'Public Works Engineer','Public Works Engineer supports engineering projects, public infrastructure, operations, inspections, planning, or technical administration in an organizational or public-sector setting.'),(322,'Power Grid Engineer','Power Grid Engineer designs, develops, integrates, tests, or maintains electrical, electronic, power, control, embedded, or hardware systems for reliable operation and practical applications.'),(323,'Metro Rail Engineer','Metro Rail Engineer supports engineering projects, public infrastructure, operations, inspections, planning, or technical administration in an organizational or public-sector setting.') ON DUPLICATE KEY UPDATE `career_id` = `career_id`;
/*!40000 ALTER TABLE `careers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `learning_resources`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `learning_resources` (
  `resource_id` int NOT NULL AUTO_INCREMENT,
  `subject_id` int DEFAULT NULL,
  `resource_title` varchar(200) NOT NULL,
  `resource_type` enum('VIDEO','PDF','BOOK','WEBSITE','COURSE','DOCUMENTATION') NOT NULL,
  `resource_url` varchar(500) DEFAULT NULL,
  `description` text,
  `difficulty` enum('BEGINNER','INTERMEDIATE','ADVANCED') DEFAULT 'BEGINNER',
  `is_verified` tinyint(1) DEFAULT '0',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `skill_id` int DEFAULT NULL,
  PRIMARY KEY (`resource_id`),
  KEY `subject_id` (`subject_id`),
  KEY `idx_learning_resources_skill_id` (`skill_id`),
  CONSTRAINT `fk_learning_resources_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`),
  CONSTRAINT `learning_resources_ibfk_1` FOREIGN KEY (`subject_id`) REFERENCES `branch_semester_subjects` (`subject_id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `learning_resources`
--

LOCK TABLES `learning_resources` WRITE;
/*!40000 ALTER TABLE `learning_resources` DISABLE KEYS */;
INSERT INTO `learning_resources` VALUES (1,NULL,'Java Learning','DOCUMENTATION','https://dev.java/learn/','Java programming learning material.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(2,NULL,'Python Official Tutorial','DOCUMENTATION','https://docs.python.org/3/tutorial/','Official Python tutorial.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(3,NULL,'Git Documentation','DOCUMENTATION','https://git-scm.com/doc','Git documentation and learning guides.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(4,NULL,'GitHub Skills','COURSE','https://skills.github.com/','Interactive GitHub learning experiences.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(5,NULL,'MDN Web Docs','DOCUMENTATION','https://developer.mozilla.org/','Web development documentation.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(6,NULL,'SQLBolt','WEBSITE','https://sqlbolt.com/','Interactive SQL learning exercises.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(7,NULL,'Spring Guides','DOCUMENTATION','https://spring.io/guides','Spring development guides.','INTERMEDIATE',0,'2026-11-28 17:13:08',NULL),(8,NULL,'Linux Documentation','DOCUMENTATION','https://www.kernel.org/doc/','Linux kernel documentation.','ADVANCED',0,'2026-11-28 17:13:08',NULL),(9,NULL,'MATLAB Documentation','DOCUMENTATION','https://www.mathworks.com/help/matlab/','MATLAB documentation and reference.','INTERMEDIATE',0,'2026-11-28 17:13:08',NULL),(10,NULL,'AutoCAD Learning','WEBSITE','https://www.autodesk.com/learn','Autodesk learning resources.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(11,NULL,'SolidWorks','WEBSITE','https://www.solidworks.com/','SolidWorks product and learning information.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(12,NULL,'NPTEL','COURSE','https://nptel.ac.in/','Online engineering and science courses.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(13,NULL,'MIT OpenCourseWare','COURSE','https://ocw.mit.edu/','Open course material across engineering and science.','INTERMEDIATE',0,'2026-11-28 17:13:08',NULL),(14,NULL,'freeCodeCamp','COURSE','https://www.freecodecamp.org/','Interactive programming and web development learning.','BEGINNER',0,'2026-11-28 17:13:08',NULL),(15,NULL,'W3Schools','WEBSITE','https://www.w3schools.com/','Introductory programming and web development tutorials.','BEGINNER',0,'2026-11-28 17:13:08',NULL) ON DUPLICATE KEY UPDATE `resource_id` = `resource_id`;
/*!40000 ALTER TABLE `learning_resources` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roadmap_items`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `roadmap_items` (
  `item_id` int NOT NULL AUTO_INCREMENT,
  `roadmap_id` int NOT NULL,
  `skill_id` int DEFAULT NULL,
  `item_title` varchar(150) NOT NULL,
  `item_description` text,
  `sequence_order` int NOT NULL,
  `status` enum('PENDING','IN_PROGRESS','COMPLETED') DEFAULT 'PENDING',
  `target_date` date DEFAULT NULL,
  `subject_id` int DEFAULT NULL,
  `estimated_minutes` int DEFAULT NULL,
  PRIMARY KEY (`item_id`),
  KEY `fk_item_roadmap` (`roadmap_id`),
  KEY `fk_item_skill` (`skill_id`),
  KEY `idx_roadmap_items_subject_id` (`subject_id`),
  CONSTRAINT `fk_item_roadmap` FOREIGN KEY (`roadmap_id`) REFERENCES `roadmaps` (`roadmap_id`),
  CONSTRAINT `fk_item_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`),
  CONSTRAINT `fk_roadmap_items_subject` FOREIGN KEY (`subject_id`) REFERENCES `branch_semester_subjects` (`subject_id`),
  CONSTRAINT `chk_roadmap_items_estimated_minutes` CHECK (((`estimated_minutes` is null) or (`estimated_minutes` > 0)))
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roadmap_items`
--

LOCK TABLES `roadmap_items` WRITE;
/*!40000 ALTER TABLE `roadmap_items` DISABLE KEYS */;
INSERT INTO `roadmap_items` VALUES (1,1,19,'Learn Data Visualization','Develop the skill: Data Visualization. Presenting information through charts and visualizations.. Related subjects: No direct subject match found',1,'IN_PROGRESS','2026-12-08',NULL,NULL),(2,1,2,'Learn Python','Develop the skill: Python. Programming language used in automation, data analysis and AI.. Related subjects: No direct subject match found',2,'IN_PROGRESS','2026-12-18',NULL,NULL),(3,1,14,'Learn SQL','Develop the skill: SQL. Query language for relational database systems.. Related subjects: No direct subject match found',3,'PENDING','2026-12-28',NULL,NULL),(4,2,7,'Learn CSS','Develop the skill: CSS. Stylesheet language for designing web interfaces.. Related subjects: No direct subject match found',1,'COMPLETED','2026-12-08',NULL,NULL),(5,2,6,'Learn HTML','Develop the skill: HTML. Markup language for structuring web pages.. Related subjects: No direct subject match found',2,'PENDING','2026-12-18',NULL,NULL),(6,2,5,'Learn JavaScript','Develop the skill: JavaScript. Programming language used for interactive web applications.. Related subjects: No direct subject match found',3,'PENDING','2026-12-28',NULL,NULL),(7,3,7,'Learn CSS','Develop the skill: CSS. Stylesheet language for designing web interfaces.. Related subjects: No direct subject match found',1,'PENDING','2026-12-08',NULL,NULL),(8,3,6,'Learn HTML','Develop the skill: HTML. Markup language for structuring web pages.. Related subjects: No direct subject match found',2,'PENDING','2026-12-18',NULL,NULL),(9,3,5,'Learn JavaScript','Develop the skill: JavaScript. Programming language used for interactive web applications.. Related subjects: No direct subject match found',3,'PENDING','2026-12-28',NULL,NULL),(10,4,7,'Learn CSS','Develop the skill: CSS. Stylesheet language for designing web interfaces.. Related subjects: No direct subject match found',1,'PENDING','2026-12-08',NULL,NULL),(11,4,6,'Learn HTML','Develop the skill: HTML. Markup language for structuring web pages.. Related subjects: No direct subject match found',2,'PENDING','2026-12-18',NULL,NULL),(12,4,5,'Learn JavaScript','Develop the skill: JavaScript. Programming language used for interactive web applications.. Related subjects: No direct subject match found',3,'PENDING','2026-12-28',NULL,NULL) ON DUPLICATE KEY UPDATE `item_id` = `item_id`;
/*!40000 ALTER TABLE `roadmap_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roadmaps`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `roadmaps` (
  `roadmap_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `roadmap_title` varchar(150) NOT NULL,
  `career_path` varchar(150) DEFAULT NULL,
  `description` text,
  `start_date` date DEFAULT NULL,
  `target_date` date DEFAULT NULL,
  `status` enum('ACTIVE','COMPLETED','PAUSED') DEFAULT 'ACTIVE',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`roadmap_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `roadmaps_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roadmaps`
--

LOCK TABLES `roadmaps` WRITE;
/*!40000 ALTER TABLE `roadmaps` DISABLE KEYS */;
INSERT INTO `roadmaps` VALUES (1,2,'Data Analyst Learning Roadmap','Data Analyst','Personalized roadmap for Data Analyst based on career skills and academic subjects.','2026-11-28','2027-05-28','ACTIVE','2026-11-28 17:26:16'),(2,2,'Web Developer Learning Roadmap','Web Developer','Personalized roadmap for Web Developer based on career skills and academic subjects.','2026-11-28','2027-05-28','ACTIVE','2026-11-28 19:26:05'),(3,2,'Web Developer Learning Roadmap','Web Developer','Personalized roadmap for Web Developer based on career skills and academic subjects.','2026-11-28','2027-05-28','ACTIVE','2026-11-28 19:43:31'),(4,2,'Web Developer Learning Roadmap','Web Developer','Personalized roadmap for Web Developer based on career skills and academic subjects.','2026-11-28','2027-05-28','ACTIVE','2026-11-28 19:43:35') ON DUPLICATE KEY UPDATE `roadmap_id` = `roadmap_id`;
/*!40000 ALTER TABLE `roadmaps` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `semesters`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `semesters` (
  `semester_id` int NOT NULL AUTO_INCREMENT,
  `semester_number` int NOT NULL,
  PRIMARY KEY (`semester_id`),
  UNIQUE KEY `semester_number` (`semester_number`),
  CONSTRAINT `semesters_chk_1` CHECK ((`semester_number` between 1 and 8))
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `semesters`
--

LOCK TABLES `semesters` WRITE;
/*!40000 ALTER TABLE `semesters` DISABLE KEYS */;
INSERT INTO `semesters` VALUES (1,1),(2,2),(3,3),(4,4),(5,5),(6,6),(7,7),(8,8) ON DUPLICATE KEY UPDATE `semester_id` = `semester_id`;
/*!40000 ALTER TABLE `semesters` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `skills`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `skills` (
  `skill_id` int NOT NULL AUTO_INCREMENT,
  `skill_name` varchar(100) NOT NULL,
  `skill_category` varchar(100) DEFAULT NULL,
  `description` text,
  PRIMARY KEY (`skill_id`),
  UNIQUE KEY `skill_name` (`skill_name`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `career_skills`
--

CREATE TABLE IF NOT EXISTS `career_skills` (
  `career_id` int NOT NULL,
  `skill_id` int NOT NULL,
  `importance` varchar(30) NOT NULL DEFAULT 'IMPORTANT',
  `recommended_level` varchar(30) NOT NULL DEFAULT 'INTERMEDIATE',
  PRIMARY KEY (`career_id`,`skill_id`),
  KEY `skill_id` (`skill_id`),
  CONSTRAINT `fk_career_skills_career` FOREIGN KEY (`career_id`) REFERENCES `careers` (`career_id`),
  CONSTRAINT `fk_career_skills_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `skills`
--

LOCK TABLES `skills` WRITE;
/*!40000 ALTER TABLE `skills` DISABLE KEYS */;
INSERT INTO `skills` VALUES (1,'Java','Programming','Programming language used for backend and application development.'),(2,'Python','Programming','Programming language used in automation, data analysis and AI.'),(3,'C','Programming','Fundamental programming language used in systems and embedded programming.'),(4,'C++','Programming','Programming language used in systems, applications and performance-intensive software.'),(5,'JavaScript','Web Development','Programming language used for interactive web applications.'),(6,'HTML','Web Development','Markup language for structuring web pages.'),(7,'CSS','Web Development','Stylesheet language for designing web interfaces.'),(8,'React','Web Development','JavaScript library for building user interfaces.'),(9,'Spring Boot','Backend Development','Java framework for building backend services and APIs.'),(10,'Data Structures and Algorithms','Computer Science','Fundamental structures and algorithms for problem solving.'),(11,'DBMS','Computer Science','Database management system concepts.'),(12,'Operating Systems','Computer Science','Operating system architecture, processes and memory concepts.'),(13,'Computer Networks','Computer Science','Networking concepts and communication protocols.'),(14,'SQL','Database','Query language for relational database systems.'),(15,'Git','Tools','Version control system.'),(16,'GitHub','Tools','Platform for collaboration and repository hosting.'),(17,'Linux','Tools','Operating system and command-line environment.'),(18,'Excel','Data','Spreadsheet analysis and data management.'),(19,'Data Visualization','Data','Presenting information through charts and visualizations.'),(20,'Machine Learning','AI','Algorithms that learn patterns from data.'),(21,'Deep Learning','AI','Machine learning methods based on neural networks.'),(22,'Embedded C','Embedded Systems','C programming for embedded hardware systems.'),(23,'MATLAB','Engineering Software','Numerical computing and engineering analysis.'),(24,'PCB Design','Electronics','Design of printed circuit boards.'),(25,'AutoCAD','Engineering Design','Computer-aided design and drafting.'),(26,'SolidWorks','Mechanical Design','3D mechanical CAD and design software.'),(27,'Structural Analysis','Civil Engineering','Analysis of structures and load behavior.'),(28,'PLC','Automation','Programmable logic controller programming.'),(29,'Communication','Professional','Professional communication and presentation skills.'),(30,'Problem Solving','Professional','Structured problem solving and reasoning.'),(31,'Teamwork','Professional','Collaboration and team-based work.'),(32,'Project Management','Professional','Planning and managing engineering projects.') ON DUPLICATE KEY UPDATE `skill_id` = `skill_id`;
/*!40000 ALTER TABLE `skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `student_profiles`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `student_profiles` (
  `profile_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `branch_id` int NOT NULL,
  `semester_id` int NOT NULL,
  `interests` text,
  `existing_skills` text,
  `career_goal` varchar(100) DEFAULT NULL,
  `daily_study_hours` decimal(4,2) DEFAULT NULL,
  PRIMARY KEY (`profile_id`),
  UNIQUE KEY `user_id` (`user_id`),
  KEY `branch_id` (`branch_id`),
  KEY `semester_id` (`semester_id`),
  CONSTRAINT `student_profiles_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `student_profiles_ibfk_2` FOREIGN KEY (`branch_id`) REFERENCES `branches` (`branch_id`),
  CONSTRAINT `student_profiles_ibfk_3` FOREIGN KEY (`semester_id`) REFERENCES `semesters` (`semester_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_profiles`
--

LOCK TABLES `student_profiles` WRITE;
/*!40000 ALTER TABLE `student_profiles` DISABLE KEYS */;
INSERT INTO `student_profiles` VALUES (3,2,1,2,'python','python, c, cpp','full stack developer',4.00) ON DUPLICATE KEY UPDATE `profile_id` = `profile_id`;
/*!40000 ALTER TABLE `student_profiles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `student_resource_progress`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `student_resource_progress` (
  `progress_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `resource_id` int NOT NULL,
  `is_bookmarked` tinyint(1) DEFAULT '0',
  `completion_status` enum('NOT_STARTED','IN_PROGRESS','COMPLETED') DEFAULT 'NOT_STARTED',
  `last_accessed` datetime DEFAULT NULL,
  PRIMARY KEY (`progress_id`),
  UNIQUE KEY `user_id` (`user_id`,`resource_id`),
  KEY `resource_id` (`resource_id`),
  CONSTRAINT `student_resource_progress_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `student_resource_progress_ibfk_2` FOREIGN KEY (`resource_id`) REFERENCES `learning_resources` (`resource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_resource_progress`
--

LOCK TABLES `student_resource_progress` WRITE;
/*!40000 ALTER TABLE `student_resource_progress` DISABLE KEYS */;
/*!40000 ALTER TABLE `student_resource_progress` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `student_skills`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `student_skills` (
  `student_skill_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `skill_id` int NOT NULL,
  `proficiency` enum('BEGINNER','INTERMEDIATE','ADVANCED') DEFAULT 'BEGINNER',
  `learning_status` enum('NOT_STARTED','LEARNING','COMPLETED') DEFAULT 'NOT_STARTED',
  PRIMARY KEY (`student_skill_id`),
  UNIQUE KEY `user_id` (`user_id`,`skill_id`),
  KEY `skill_id` (`skill_id`),
  CONSTRAINT `student_skills_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `student_skills_ibfk_2` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `student_skills`
--

LOCK TABLES `student_skills` WRITE;
/*!40000 ALTER TABLE `student_skills` DISABLE KEYS */;
/*!40000 ALTER TABLE `student_skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `study_tasks`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `study_tasks` (
  `task_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `roadmap_id` int NOT NULL,
  `roadmap_item_id` int DEFAULT NULL,
  `subject_id` int DEFAULT NULL,
  `task_title` varchar(150) NOT NULL,
  `description` text,
  `scheduled_date` date NOT NULL,
  `start_time` time DEFAULT NULL,
  `end_time` time DEFAULT NULL,
  `estimated_minutes` int DEFAULT NULL,
  `priority` enum('LOW','MEDIUM','HIGH') DEFAULT 'MEDIUM',
  `status` enum('PENDING','IN_PROGRESS','COMPLETED') DEFAULT 'PENDING',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`task_id`),
  KEY `user_id` (`user_id`),
  KEY `roadmap_id` (`roadmap_id`),
  KEY `idx_study_tasks_roadmap_item_id` (`roadmap_item_id`),
  KEY `subject_id` (`subject_id`),
  CONSTRAINT `fk_study_tasks_roadmap_item` FOREIGN KEY (`roadmap_item_id`) REFERENCES `roadmap_items` (`item_id`),
  CONSTRAINT `study_tasks_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `study_tasks_ibfk_2` FOREIGN KEY (`roadmap_id`) REFERENCES `roadmaps` (`roadmap_id`),
  CONSTRAINT `study_tasks_ibfk_3` FOREIGN KEY (`subject_id`) REFERENCES `branch_semester_subjects` (`subject_id`),
  CONSTRAINT `study_tasks_chk_1` CHECK (((`estimated_minutes` is null) or (`estimated_minutes` > 0))),
  CONSTRAINT `study_tasks_chk_2` CHECK (((`start_time` is null) or (`end_time` is null) or (`end_time` > `start_time`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `study_tasks`
--

LOCK TABLES `study_tasks` WRITE;
/*!40000 ALTER TABLE `study_tasks` DISABLE KEYS */;
/*!40000 ALTER TABLE `study_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

-- OAuth-created accounts intentionally have no password credential.
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `users` (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `email` varchar(150) NOT NULL,
  `password_hash` varchar(255) DEFAULT NULL,
  `role` enum('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `study_schedules`
--

CREATE TABLE IF NOT EXISTS `study_schedules` (
  `schedule_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `title` varchar(200) NOT NULL,
  `description` text,
  `study_date` date NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`schedule_id`),
  KEY `idx_study_schedules_user_date` (`user_id`,`study_date`,`start_time`),
  CONSTRAINT `fk_study_schedules_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `chk_study_schedules_time` CHECK ((`end_time` > `start_time`)),
  CONSTRAINT `chk_study_schedules_status` CHECK ((`status` in ('PENDING','IN_PROGRESS','COMPLETED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Table structure for table `google_identities`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `google_identities` (
  `google_sub` varchar(255) NOT NULL,
  `user_id` int NOT NULL,
  `avatar_url` varchar(1000) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`google_sub`),
  UNIQUE KEY `uq_google_identities_user` (`user_id`),
  CONSTRAINT `fk_google_identity_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `github_identities`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `github_identities` (
  `github_user_id` varchar(128) NOT NULL,
  `user_id` int NOT NULL,
  `github_login` varchar(255) NOT NULL,
  `email` varchar(150) NOT NULL,
  `avatar_url` varchar(1000) DEFAULT NULL,
  `encrypted_access_token` text DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`github_user_id`),
  UNIQUE KEY `uq_github_identities_user` (`user_id`),
  CONSTRAINT `fk_github_identity_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `gmail_connections`
--

CREATE TABLE IF NOT EXISTS `gmail_connections` (
  `user_id` int NOT NULL,
  `google_sub` varchar(255) NOT NULL,
  `email` varchar(150) NOT NULL,
  `encrypted_access_token` text NOT NULL,
  `encrypted_refresh_token` text NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_gmail_connections_google_sub` (`google_sub`),
  CONSTRAINT `fk_gmail_connection_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Table structure for table `auth_sessions`
--

CREATE TABLE IF NOT EXISTS `auth_sessions` (
  `token_hash` char(64) NOT NULL,
  `user_id` int NOT NULL,
  `expires_at` timestamp NOT NULL,
  PRIMARY KEY (`token_hash`),
  KEY `idx_auth_sessions_expiration` (`expires_at`),
  CONSTRAINT `fk_auth_sessions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Table structure for table `password_reset_tokens`
--

CREATE TABLE IF NOT EXISTS `password_reset_tokens` (
  `reset_token_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `code_hash` varchar(100) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `used_at` datetime(6) DEFAULT NULL,
  `attempts` int NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`reset_token_id`),
  KEY `idx_password_reset_user_created` (`user_id`,`created_at`),
  KEY `idx_password_reset_expiration` (`expires_at`),
  CONSTRAINT `fk_password_reset_tokens_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Meenakshi','meenakshi123@gmail.com','$2a$12$MQ4KhbQWvAlDTTaSRa2t.OEZ//Zujx6Wy/6MyB.F7hHt3cgyHYXMa','STUDENT','2026-11-28 15:52:01'),(2,'user1','user1@gmail.com','$2a$12$FfFf2EkAaOut51eOHMPx6.H8xky124wM9H4CXWFPgTMk0m8iLBk9a','STUDENT','2026-11-28 15:53:12'),(3,'Namratha','namratha@gmail.com','$2a$12$JLPmKcBAVg3EyxrWS3lvWOw7rOmKqmwvbD2foDXFsOpTTI7RZDNWe','STUDENT','2026-12-06 10:41:53') ON DUPLICATE KEY UPDATE `user_id` = `user_id`;
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'smart_engineering_roadmap'
--

--
-- Dumping routines for database 'smart_engineering_roadmap'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-06 12:20:39
