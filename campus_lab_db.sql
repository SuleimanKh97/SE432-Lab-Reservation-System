-- ============================================================================
-- SE432 University Laboratory, Equipment & Specialized Facilities
-- Reservation System - MySQL Relational Database Schema & Seed Data
-- Database: campus_lab_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `campus_lab_db`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `campus_lab_db`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `reservation_approval_history`;
DROP TABLE IF EXISTS `maintenance_schedules`;
DROP TABLE IF EXISTS `reservations`;
DROP TABLE IF EXISTS `meeting_rooms`;
DROP TABLE IF EXISTS `scientific_equipment`;
DROP TABLE IF EXISTS `computer_workstations`;
DROP TABLE IF EXISTS `laboratories`;
DROP TABLE IF EXISTS `resources`;
DROP TABLE IF EXISTS `users`;
DROP TABLE IF EXISTS `system_settings`;
DROP TABLE IF EXISTS `resource_categories`;
DROP TABLE IF EXISTS `departments`;
DROP TABLE IF EXISTS `faculties`;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. Faculties
-- ----------------------------------------------------------------------------
CREATE TABLE `faculties` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(150) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_faculties_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Departments
-- ----------------------------------------------------------------------------
CREATE TABLE `departments` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `faculty_id` INT NOT NULL,
    `name` VARCHAR(150) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_departments_faculty_name` (`faculty_id`, `name`),
    INDEX `idx_departments_faculty_id` (`faculty_id`),
    CONSTRAINT `fk_departments_faculty`
        FOREIGN KEY (`faculty_id`) REFERENCES `faculties` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. Resource Categories
-- ----------------------------------------------------------------------------
CREATE TABLE `resource_categories` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `description` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_resource_categories_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. System Settings
-- ----------------------------------------------------------------------------
CREATE TABLE `system_settings` (
    `setting_key` VARCHAR(100) NOT NULL,
    `setting_value` VARCHAR(255) NOT NULL,
    `description` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. Users
-- ----------------------------------------------------------------------------
CREATE TABLE `users` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `full_name` VARCHAR(120) NOT NULL,
    `email` VARCHAR(150) NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL,
    `role` VARCHAR(30) NOT NULL DEFAULT 'STUDENT',
    `faculty` VARCHAR(150) DEFAULT NULL,
    `department` VARCHAR(150) DEFAULT NULL,
    `university_id` VARCHAR(50) NOT NULL,
    `blocked` TINYINT(1) NOT NULL DEFAULT 0,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uq_users_email` (`email`),
    UNIQUE KEY `uq_users_university_id` (`university_id`),
    INDEX `idx_users_role` (`role`),
    INDEX `idx_users_department` (`department`),
    CONSTRAINT `chk_users_role`
        CHECK (`role` IN ('STUDENT', 'FACULTY', 'LAB_ADMIN', 'SYSTEM_ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. Resources (Base table for Class Table Inheritance)
-- ----------------------------------------------------------------------------
CREATE TABLE `resources` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(150) NOT NULL,
    `description` TEXT DEFAULT NULL,
    `resource_type` VARCHAR(40) NOT NULL,
    `category` VARCHAR(100) DEFAULT NULL,
    `faculty` VARCHAR(150) DEFAULT NULL,
    `department` VARCHAR(150) DEFAULT NULL,
    `location` VARCHAR(150) DEFAULT NULL,
    `capacity` INT DEFAULT NULL,
    `availability_status` VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    `operating_hours` VARCHAR(50) DEFAULT '08:00-20:00',
    `image_path` VARCHAR(255) DEFAULT NULL,
    `student_accessible` TINYINT(1) NOT NULL DEFAULT 1,
    `managed_by_lab_admin_id` INT DEFAULT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_resources_name` (`name`),
    INDEX `idx_resources_type` (`resource_type`),
    INDEX `idx_resources_faculty_dept` (`faculty`, `department`),
    INDEX `idx_resources_location` (`location`),
    INDEX `idx_resources_status` (`availability_status`),
    INDEX `idx_resources_category` (`category`),
    INDEX `idx_resources_lab_admin` (`managed_by_lab_admin_id`),
    CONSTRAINT `fk_resources_lab_admin`
        FOREIGN KEY (`managed_by_lab_admin_id`) REFERENCES `users` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `chk_resources_type`
        CHECK (`resource_type` IN ('LABORATORY', 'COMPUTER_WORKSTATION', 'SCIENTIFIC_EQUIPMENT', 'MEETING_ROOM')),
    CONSTRAINT `chk_resources_status`
        CHECK (`availability_status` IN ('AVAILABLE', 'UNAVAILABLE', 'UNDER_MAINTENANCE', 'INACTIVE')),
    CONSTRAINT `chk_resources_capacity`
        CHECK (`capacity` IS NULL OR `capacity` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. Laboratories (Subtype table)
-- ----------------------------------------------------------------------------
CREATE TABLE `laboratories` (
    `resource_id` INT NOT NULL,
    `lab_number` VARCHAR(50) DEFAULT NULL,
    `lab_supervisor` VARCHAR(120) DEFAULT NULL,
    `available_workstations` INT DEFAULT NULL,
    `supported_activities` TEXT DEFAULT NULL,
    PRIMARY KEY (`resource_id`),
    CONSTRAINT `fk_laboratories_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `chk_laboratories_workstations`
        CHECK (`available_workstations` IS NULL OR `available_workstations` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. Computer Workstations (Subtype table)
-- ----------------------------------------------------------------------------
CREATE TABLE `computer_workstations` (
    `resource_id` INT NOT NULL,
    `computer_specs` TEXT DEFAULT NULL,
    `installed_software` TEXT DEFAULT NULL,
    `operating_system` VARCHAR(100) DEFAULT NULL,
    PRIMARY KEY (`resource_id`),
    CONSTRAINT `fk_workstations_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. Scientific Equipment (Subtype table)
-- ----------------------------------------------------------------------------
CREATE TABLE `scientific_equipment` (
    `resource_id` INT NOT NULL,
    `equipment_model` VARCHAR(120) DEFAULT NULL,
    `serial_number` VARCHAR(100) DEFAULT NULL,
    `usage_instructions` TEXT DEFAULT NULL,
    `required_training` VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`resource_id`),
    CONSTRAINT `fk_equipment_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 10. Meeting Rooms (Subtype table)
-- ----------------------------------------------------------------------------
CREATE TABLE `meeting_rooms` (
    `resource_id` INT NOT NULL,
    `room_number` VARCHAR(50) DEFAULT NULL,
    `seating_capacity` INT DEFAULT NULL,
    `available_facilities` TEXT DEFAULT NULL,
    PRIMARY KEY (`resource_id`),
    CONSTRAINT `fk_meeting_rooms_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `chk_meeting_rooms_seating`
        CHECK (`seating_capacity` IS NULL OR `seating_capacity` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 11. Reservations
-- ----------------------------------------------------------------------------
CREATE TABLE `reservations` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `user_id` INT NOT NULL,
    `resource_id` INT NOT NULL,
    `reservation_date` DATE NOT NULL,
    `start_time` TIME NOT NULL,
    `end_time` TIME NOT NULL,
    `purpose` VARCHAR(500) NOT NULL,
    `status` VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL',
    `rejection_reason` VARCHAR(500) DEFAULT NULL,
    `approved_by` INT DEFAULT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_reservations_slot` (`resource_id`, `reservation_date`, `status`, `start_time`, `end_time`),
    INDEX `idx_reservations_user` (`user_id`, `reservation_date`),
    INDEX `idx_reservations_status` (`status`),
    CONSTRAINT `fk_reservations_user`
        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_reservations_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_reservations_approved_by`
        FOREIGN KEY (`approved_by`) REFERENCES `users` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `chk_reservations_time`
        CHECK (`end_time` > `start_time`),
    CONSTRAINT `chk_reservations_status`
        CHECK (`status` IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 12. Maintenance Schedules
-- ----------------------------------------------------------------------------
CREATE TABLE `maintenance_schedules` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `resource_id` INT NOT NULL,
    `scheduled_by` INT DEFAULT NULL,
    `maintenance_date` DATE NOT NULL,
    `start_time` TIME NOT NULL,
    `end_time` TIME NOT NULL,
    `reason` VARCHAR(500) NOT NULL,
    `status` VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_maintenance_slot` (`resource_id`, `maintenance_date`, `status`, `start_time`, `end_time`),
    CONSTRAINT `fk_maintenance_resource`
        FOREIGN KEY (`resource_id`) REFERENCES `resources` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_maintenance_scheduled_by`
        FOREIGN KEY (`scheduled_by`) REFERENCES `users` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `chk_maintenance_time`
        CHECK (`end_time` > `start_time`),
    CONSTRAINT `chk_maintenance_status`
        CHECK (`status` IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 13. Reservation Approval History (Audit Log)
-- ----------------------------------------------------------------------------
CREATE TABLE `reservation_approval_history` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `reservation_id` INT NOT NULL,
    `action_by` INT DEFAULT NULL,
    `previous_status` VARCHAR(30) DEFAULT NULL,
    `new_status` VARCHAR(30) NOT NULL,
    `notes` VARCHAR(500) DEFAULT NULL,
    `action_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_history_reservation` (`reservation_id`, `action_at`),
    CONSTRAINT `fk_history_reservation`
        FOREIGN KEY (`reservation_id`) REFERENCES `reservations` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_history_action_by`
        FOREIGN KEY (`action_by`) REFERENCES `users` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SEED DATA
-- ============================================================================

INSERT INTO `faculties` (`id`, `name`) VALUES
(1, 'Faculty of Computing & IT'),
(2, 'Faculty of Engineering'),
(3, 'Faculty of Science'),
(4, 'Faculty of Medicine & Health Sciences');

INSERT INTO `departments` (`id`, `faculty_id`, `name`) VALUES
(1, 1, 'Computer Science'),
(2, 1, 'Software Engineering'),
(3, 2, 'Electrical Engineering'),
(4, 2, 'Mechanical Engineering'),
(5, 3, 'Chemistry'),
(6, 3, 'Physics'),
(7, 4, 'Biomedical Sciences');

INSERT INTO `resource_categories` (`id`, `name`, `description`) VALUES
(1, 'Computing & AI', 'High-performance computing labs and GPU workstations'),
(2, 'Electronics & Robotics', 'Embedded systems, circuits, and robotics labs'),
(3, 'Analytical Instruments', 'Precision scientific instruments and spectrometers'),
(4, 'Collaboration Spaces', 'Seminar, defense, and research project meeting rooms');

INSERT INTO `system_settings` (`setting_key`, `setting_value`, `description`) VALUES
('max_reservation_hours', '4', 'Maximum allowed duration in hours per reservation request'),
('max_advance_booking_days', '30', 'Maximum days in advance a user can submit a reservation'),
('max_upload_size_mb', '5', 'Maximum image upload size in megabytes'),
('default_operating_hours', '08:00-20:00', 'Default daily operating window for university resources'),
('require_lab_admin_approval', 'true', 'Whether reservations start in PENDING_APPROVAL until approved');

-- Demo Accounts (All use password: Password123! hashed with PBKDF2WithHmacSHA256, 65536 iterations)
INSERT INTO `users` (`id`, `full_name`, `email`, `password_hash`, `role`, `faculty`, `department`, `university_id`, `blocked`) VALUES
(1, 'Sara Al-Mansoor', 'student@uni.edu',
 'pbkdf2:65536:zalOk6pgRz+FptePH+bkwQ==:JFdRb88KKkao/QJaOInRfukeWnE666pnW5e8fP2Antk=',
 'STUDENT', 'Faculty of Computing & IT', 'Software Engineering', 'STU-2026-001', 0),
(2, 'Dr. Omar Hassan', 'faculty@uni.edu',
 'pbkdf2:65536:P6t+aci40Ee5j61yt2BA1Q==:UiqpXQ/q1lmnNOCLYbFWyRpnXrWa15Mqzvv4p7D5mVE=',
 'FACULTY', 'Faculty of Engineering', 'Electrical Engineering', 'FAC-2026-001', 0),
(3, 'Eng. Khalid Al-Zahrani', 'labadmin@uni.edu',
 'pbkdf2:65536:CCErVgM8CrxV+U64NqusoA==:POj584DJ2Za7MJDMmbnjTYysn60ILRJEwF+XJujTl0Q=',
 'LAB_ADMIN', 'Faculty of Computing & IT', 'Software Engineering', 'LAB-2026-001', 0),
(4, 'System Administrator', 'admin@uni.edu',
 'pbkdf2:65536:TLZWnmiB7uC2khfdWtI6tg==:/5xlZn0gVVSfGVeORDRK/yn17W2vNuhfdYbQFTaElRc=',
 'SYSTEM_ADMIN', 'Faculty of Computing & IT', 'Computer Science', 'ADM-2026-001', 0);

-- Sample Resources (Covering all 4 resource types)
INSERT INTO `resources` (`id`, `name`, `description`, `resource_type`, `category`, `faculty`, `department`, `location`, `capacity`, `availability_status`, `operating_hours`, `image_path`, `student_accessible`, `managed_by_lab_admin_id`) VALUES
(1, 'Software Engineering & Distributed Systems Lab',
 'Modern teaching and capstone lab equipped with dual-monitor developer machines, local Kubernetes testbed, and smart projection wall.',
 'LABORATORY', 'Computing & AI', 'Faculty of Computing & IT', 'Software Engineering', 'Building A, Room 204', 32, 'AVAILABLE', '08:00-20:00', NULL, 1, 3),

(2, 'Robotics & Embedded Systems Lab',
 'Hands-on electronics lab with oscilloscopes, soldering stations, FPGA kits, and ROS-compatible robotic platforms.',
 'LABORATORY', 'Electronics & Robotics', 'Faculty of Engineering', 'Electrical Engineering', 'Engineering Wing, Room E-112', 24, 'AVAILABLE', '08:00-18:00', NULL, 1, 3),

(3, 'Deep Learning GPU Workstation #01',
 'Dedicated high-memory workstation for neural network training, computer vision benchmarks, and large-scale simulation.',
 'COMPUTER_WORKSTATION', 'Computing & AI', 'Faculty of Computing & IT', 'Computer Science', 'Building A, AI Studio 310', 2, 'AVAILABLE', '08:00-22:00', NULL, 1, 3),

(4, 'Scanning Electron Microscope (SEM-500)',
 'High-resolution scanning electron microscope for nanoscale material characterization. Restricted to trained faculty and authorized researchers.',
 'SCIENTIFIC_EQUIPMENT', 'Analytical Instruments', 'Faculty of Science', 'Physics', 'Science Center, Basement B-08', 2, 'AVAILABLE', '09:00-17:00', NULL, 0, 3),

(5, 'FTIR Infrared Spectrometer',
 'Fourier-transform infrared spectrometer for organic and inorganic chemical sample analysis.',
 'SCIENTIFIC_EQUIPMENT', 'Analytical Instruments', 'Faculty of Science', 'Chemistry', 'Science Center, Room S-215', 3, 'AVAILABLE', '08:30-17:30', NULL, 1, 3),

(6, 'Research Seminar & Thesis Defense Room',
 'Soundproof conference room with 4K video conferencing, interactive digital whiteboard, and recording suite.',
 'MEETING_ROOM', 'Collaboration Spaces', 'Faculty of Computing & IT', 'Software Engineering', 'Building A, Room 401', 16, 'AVAILABLE', '08:00-20:00', NULL, 1, 3);

-- Subtype Details
INSERT INTO `laboratories` (`resource_id`, `lab_number`, `lab_supervisor`, `available_workstations`, `supported_activities`) VALUES
(1, 'SE-204', 'Eng. Khalid Al-Zahrani', 32, 'Java Enterprise Development, Software Testing, Agile Capstone Projects, Docker & CI/CD Workshops'),
(2, 'EE-112', 'Dr. Omar Hassan', 24, 'Circuit Prototyping, Embedded C/FPGA Labs, Autonomous Robotics Testing, PCB Soldering');

INSERT INTO `computer_workstations` (`resource_id`, `computer_specs`, `installed_software`, `operating_system`) VALUES
(3, 'AMD Threadripper PRO 5975WX, 256GB ECC RAM, 2x NVIDIA RTX 4090 24GB, 4TB NVMe SSD',
 'PyTorch 2.2, TensorFlow, CUDA 12.2, MATLAB R2024a, IntelliJ IDEA, Docker, JupyterLab',
 'Ubuntu 22.04 LTS');

INSERT INTO `scientific_equipment` (`resource_id`, `equipment_model`, `serial_number`, `usage_instructions`, `required_training`) VALUES
(4, 'JEOL JSM-IT500HR', 'SEM-2024-88412',
 'Verify vacuum pressure < 1e-4 Pa before activating electron beam. Mount dry conductive samples only. Log beam hours after use.',
 'Level-2 Electron Microscopy Safety Certification'),
(5, 'Thermo Scientific Nicolet iS50', 'FTIR-2023-44209',
 'Clean ATR diamond crystal with isopropanol before and after measurements. Collect background spectrum prior to sample scan.',
 'Basic Spectroscopy Lab Orientation');

INSERT INTO `meeting_rooms` (`resource_id`, `room_number`, `seating_capacity`, `available_facilities`) VALUES
(6, 'A-401', 16, '4K Laser Projector, Polycom Video Conferencing, Interactive Smartboard, Wireless Screen Sharing, High-Speed Ethernet');

-- Sample Maintenance Schedule
INSERT INTO `maintenance_schedules` (`id`, `resource_id`, `scheduled_by`, `maintenance_date`, `start_time`, `end_time`, `reason`, `status`) VALUES
(1, 4, 3, '2026-12-20', '09:00:00', '12:00:00', 'Quarterly vacuum pump calibration and filament inspection', 'SCHEDULED'),
(2, 3, 3, '2026-12-22', '18:00:00', '20:00:00', 'NVIDIA CUDA driver upgrade and thermal paste servicing', 'SCHEDULED');

-- Sample Reservations
INSERT INTO `reservations` (`id`, `user_id`, `resource_id`, `reservation_date`, `start_time`, `end_time`, `purpose`, `status`, `rejection_reason`, `approved_by`) VALUES
(1, 1, 1, '2026-12-15', '10:00:00', '12:00:00', 'SE432 Capstone integration testing session with project team', 'APPROVED', NULL, 3),
(2, 1, 3, '2026-12-16', '14:00:00', '16:00:00', 'Training CNN model for final year computer vision assignment', 'PENDING_APPROVAL', NULL, NULL),
(3, 2, 4, '2026-12-17', '10:00:00', '12:00:00', 'Research: Nanostructure imaging for funded solar cell grant', 'APPROVED', NULL, 3),
(4, 2, 6, '2026-12-18', '13:00:00', '15:00:00', 'Teaching: Graduate research seminar and thesis proposal review', 'PENDING_APPROVAL', NULL, NULL);

-- Sample Approval History
INSERT INTO `reservation_approval_history` (`id`, `reservation_id`, `action_by`, `previous_status`, `new_status`, `notes`) VALUES
(1, 1, 1, NULL, 'PENDING_APPROVAL', 'Reservation submitted'),
(2, 1, 3, 'PENDING_APPROVAL', 'APPROVED', 'Approved for SE432 capstone team testing'),
(3, 2, 1, NULL, 'PENDING_APPROVAL', 'Reservation submitted'),
(4, 3, 2, NULL, 'PENDING_APPROVAL', 'Reservation submitted'),
(5, 3, 3, 'PENDING_APPROVAL', 'APPROVED', 'Verified Level-2 SEM certification for Dr. Omar Hassan'),
(6, 4, 2, NULL, 'PENDING_APPROVAL', 'Reservation submitted');
