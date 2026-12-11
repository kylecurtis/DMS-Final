-- Creates the Equipment table and the 20 sample records used by the
-- Aerospace Equipment Maintenance Tracker. Dates are stored as yyyy-MM-dd text.

CREATE TABLE Equipment (
    equipment_id      INTEGER PRIMARY KEY,
    equipment_name    TEXT NOT NULL,
    equipment_type    TEXT NOT NULL,
    last_inspection   TEXT NOT NULL,
    next_inspection   TEXT NOT NULL,
    status            TEXT NOT NULL,
    criticality_level INTEGER NOT NULL CHECK (criticality_level BETWEEN 1 AND 3)
);

INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (1, 'Portable Generator', 'Power', '2026-10-01', '2026-10-31', 'Operational', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (2, 'Digital Multimeter', 'Electric', '2026-10-10', '2026-10-24', 'Due Soon', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (3, 'Air Compressor', 'Facility', '2026-09-17', '2026-12-16', 'Operational', 1);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (4, 'Hydraulic Lift Table', 'Material', '2026-09-22', '2026-10-22', 'Service Required', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (5, 'Emergency Power Supply', 'Power', '2026-09-03', '2026-10-10', 'Out of Service', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (6, 'Battery Charger', 'Electric', '2026-08-15', '2026-11-15', 'Operational', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (7, 'Forklift', 'Vehicle', '2026-07-01', '2027-01-01', 'Operational', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (8, 'Floor Jack', 'Material', '2026-09-30', '2026-10-30', 'Due Soon', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (9, 'Pressure Washer', 'Facility', '2026-06-01', '2026-12-01', 'Operational', 1);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (10, 'Drill Press', 'Tools', '2026-10-05', '2026-11-05', 'Operational', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (11, 'Welding Machine', 'Power', '2026-09-01', '2026-10-15', 'Service Required', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (12, 'Torque Wrench Set', 'Tools', '2026-04-01', '2027-04-01', 'Operational', 1);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (13, 'Extension Ladder', 'Safety', '2026-08-01', '2026-11-01', 'Due Soon', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (14, 'Fire Extinguisher', 'Safety', '2026-09-15', '2026-10-29', 'Operational', 3);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (15, 'Shop Vacuum', 'Facility', '2026-03-10', '2027-03-10', 'Operational', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (16, 'Tool Cart', 'Material', '2026-05-01', '2026-10-01', 'Out of Service', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (17, 'Bench Grinder', 'Tools', '2026-07-20', '2027-01-20', 'Operational', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (18, 'Work Light', 'Electric', '2026-10-12', '2027-01-12', 'Operational', 1);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (19, 'Tire Inflator', 'Facility', '2026-09-25', '2026-10-25', 'Due Soon', 2);
INSERT INTO Equipment (equipment_id, equipment_name, equipment_type, last_inspection, next_inspection, status, criticality_level) VALUES (20, 'Hand Truck', 'Material', '2026-08-10', '2026-11-10', 'Operational', 3);
