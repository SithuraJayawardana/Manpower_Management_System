-- ========================================================
-- Manpower Management System
-- Initial Skills Catalogue
-- ========================================================

INSERT INTO skills
    (skill_name, category, description, standard_daily_rate)
VALUES
    ('Masonry', 'Construction',
     'Bricklaying and plastering', 4500.00),

    ('Carpentry', 'Construction',
     'Woodwork and framing', 4200.00),

    ('Electrician', 'Electrical',
     'Electrical installation and maintenance', 3500.00),

    ('Plumber', 'Construction',
     'Pipe fitting and plumbing maintenance', 4000.00),

    ('General Helper', 'General',
     'Material handling and general assistance', 3000.00),

    ('Welder', 'Metalwork',
     'Metal fabrication and welding', 5000.00),

    ('Painter', 'Construction',
     'Interior and exterior painting', 3800.00),

    ('Machine Operator', 'Industrial',
     'Industrial machinery operation', 5500.00)

ON DUPLICATE KEY UPDATE
    skill_name = skill_name;