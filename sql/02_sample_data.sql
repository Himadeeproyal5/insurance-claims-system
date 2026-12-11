-- Sample data loaded at start-up (ids are assigned 1, 2, 3 ... in insert order)

INSERT INTO customers (full_name, email, phone, city, created_at) VALUES
('Ravi Kumar',       'ravi.kumar@example.com',   '9840012345', 'Chennai',   '2025-12-02 10:15:00'),
('Priya Sharma',     'priya.sharma@example.com', '9880023456', 'Bengaluru', '2026-01-18 11:40:00'),
('Arjun Reddy',      'arjun.reddy@example.com',  '9849034567', 'Hyderabad', '2026-01-05 09:05:00'),
('Sneha Iyer',       'sneha.iyer@example.com',   '9841045678', 'Chennai',   '2025-12-20 16:30:00'),
('Mohammed Faizal',  'faizal.m@example.com',     '9847056789', 'Kochi',     '2024-12-11 12:00:00'),
('Kavya Nair',       'kavya.nair@example.com',   '9886067890', 'Bengaluru', '2026-04-22 14:45:00'),
('Rahul Verma',      'rahul.verma@example.com',  '9822078901', 'Pune',      '2026-05-25 17:20:00'),
('Divya Menon',      'divya.menon@example.com',  '9848089012', 'Hyderabad', '2026-02-14 08:55:00');

INSERT INTO policies (policy_number, customer_id, policy_type, sum_insured, annual_premium, start_date, end_date, status) VALUES
('POL-2026-0001', 1, 'HEALTH',  500000.00, 12000.00, '2026-01-01', '2026-12-31', 'ACTIVE'),
('POL-2026-0002', 1, 'MOTOR',   300000.00,  8500.00, '2026-03-15', '2027-03-14', 'ACTIVE'),
('POL-2026-0003', 2, 'HEALTH', 1000000.00, 21000.00, '2026-02-01', '2027-01-31', 'ACTIVE'),
('POL-2026-0004', 3, 'MOTOR',   600000.00, 14000.00, '2026-01-10', '2027-01-09', 'ACTIVE'),
('POL-2026-0005', 3, 'HOME',   2500000.00,  9000.00, '2026-04-01', '2027-03-31', 'ACTIVE'),
('POL-2026-0006', 4, 'LIFE',   5000000.00, 30000.00, '2026-01-01', '2046-12-31', 'ACTIVE'),
('POL-2025-0007', 5, 'HEALTH',  300000.00,  7500.00, '2025-01-01', '2025-12-31', 'EXPIRED'),
('POL-2026-0008', 5, 'MOTOR',   400000.00,  9800.00, '2026-02-20', '2027-02-19', 'ACTIVE'),
('POL-2026-0009', 6, 'HEALTH',  500000.00, 11000.00, '2026-05-01', '2027-04-30', 'ACTIVE'),
('POL-2026-0010', 7, 'HOME',   1500000.00,  6500.00, '2026-06-01', '2027-05-31', 'CANCELLED'),
('POL-2026-0011', 8, 'HEALTH',  700000.00, 15000.00, '2026-03-01', '2027-02-28', 'ACTIVE'),
('POL-2026-0012', 8, 'MOTOR',   250000.00,  6000.00, '2026-07-01', '2027-06-30', 'ACTIVE');

INSERT INTO claims (claim_number, policy_id, incident_date, claim_amount, approved_amount, description, remarks, status, created_at, updated_at) VALUES
('CLM-2025-0001',  7, '2025-06-12',  85000.00,  80000.00, 'Hospitalisation for dengue fever',            'Room rent cap applied',                'SETTLED',      '2025-06-15 10:00:00', '2025-07-01 15:00:00'),
('CLM-2026-0002',  1, '2026-02-08', 120000.00, 120000.00, 'Emergency appendectomy',                      'Cashless at network hospital',         'SETTLED',      '2026-02-09 09:30:00', '2026-02-20 12:00:00'),
('CLM-2026-0003',  2, '2026-04-22',  45000.00,  38000.00, 'Rear bumper damage in a city accident',       'Depreciation applied on plastic parts', 'APPROVED',    '2026-04-23 11:00:00', '2026-05-02 16:10:00'),
('CLM-2026-0004',  3, '2026-03-30', 250000.00,      NULL, 'Knee ligament reconstruction surgery',        NULL,                                   'UNDER_REVIEW', '2026-04-02 13:20:00', '2026-04-05 10:00:00'),
('CLM-2026-0005',  4, '2026-05-05', 180000.00, 175000.00, 'Front collision on the highway',              'Surveyor report accepted',             'SETTLED',      '2026-05-06 08:45:00', '2026-05-28 17:30:00'),
('CLM-2026-0006',  4, '2026-08-19',  60000.00,      0.00, 'Engine damage after driving through flood',   'Engine protection add-on not taken',   'REJECTED',     '2026-08-20 09:10:00', '2026-08-27 14:00:00'),
('CLM-2026-0007',  5, '2026-07-11', 320000.00, 300000.00, 'Water damage to ground floor after heavy rain','Excess of 20,000 deducted',            'APPROVED',     '2026-07-13 10:30:00', '2026-08-01 11:45:00'),
('CLM-2026-0008',  8, '2026-06-02',  95000.00,      NULL, 'Windscreen and side mirror replacement',      NULL,                                   'SUBMITTED',    '2026-06-03 18:00:00', '2026-06-03 18:00:00'),
('CLM-2026-0009',  9, '2026-09-14', 280000.00, 270000.00, 'Cardiac angioplasty',                         'Consumables not payable',              'SETTLED',      '2026-09-15 07:50:00', '2026-10-01 13:15:00'),
('CLM-2026-0010',  9, '2026-11-02', 150000.00,      NULL, 'Follow-up cardiac treatment',                 NULL,                                   'UNDER_REVIEW', '2026-11-03 12:40:00', '2026-11-06 09:00:00'),
('CLM-2026-0011', 11, '2026-04-18', 400000.00, 390000.00, 'Hospitalisation after a road accident',       'Non-medical items deducted',           'SETTLED',      '2026-04-19 15:25:00', '2026-05-10 10:20:00'),
('CLM-2026-0012', 11, '2026-10-07',  60000.00,      NULL, 'Physiotherapy sessions',                      NULL,                                   'SUBMITTED',    '2026-10-08 10:05:00', '2026-10-08 10:05:00'),
('CLM-2026-0013', 12, '2026-09-25',  30000.00,      0.00, 'Scratches on the left door',                  'Damage existed before policy start',   'REJECTED',     '2026-09-26 16:35:00', '2026-10-03 11:00:00'),
('CLM-2026-0014',  1, '2026-09-03', 200000.00, 190000.00, 'Fracture surgery after a fall',               'Implant cost capped',                  'APPROVED',     '2026-09-04 09:15:00', '2026-09-18 15:40:00'),
('CLM-2026-0015',  3, '2026-11-20',  40000.00,      NULL, 'Diagnostic tests and consultations',          NULL,                                   'SUBMITTED',    '2026-11-21 11:30:00', '2026-11-21 11:30:00'),
('CLM-2026-0016',  2, '2026-10-14',  25000.00,      NULL, 'Theft of music system and alloy wheels',      NULL,                                   'SUBMITTED',    '2026-10-15 19:00:00', '2026-10-15 19:00:00');
