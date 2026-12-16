-- Выполнять один раз в отдельном пустом учебном проекте Supabase.
-- При совпадении имён транзакция прервётся. Все данные учебные.
BEGIN;
SET LOCAL search_path TO public;
CREATE TABLE printers (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE
);
CREATE TABLE materials (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);
CREATE TABLE requests (
    id INTEGER PRIMARY KEY,
    part_name TEXT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    material_id INTEGER NOT NULL REFERENCES materials(id),
    status TEXT NOT NULL CHECK (status IN ('queued','printing','completed','cancelled','review'))
);
CREATE TABLE print_attempts (
    id INTEGER PRIMARY KEY,
    request_id INTEGER NOT NULL REFERENCES requests(id),
    printer_id INTEGER NOT NULL REFERENCES printers(id),
    job_id TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('printing','completed','cancelled')),
    UNIQUE (printer_id, job_id)
);
INSERT INTO printers VALUES (1,'FullHeat'), (2,'FullHeat2'), (3,'Учебный 3');
INSERT INTO materials VALUES (1,'PLA'), (2,'PETG'), (3,'ABS'), (4,'TPU'), (5,'PLA Silk');
INSERT INTO requests VALUES
    (27,'Башенка',2,2,'review'),
    (28,'Втулка',1,2,'completed'),
    (29,'Держатель',3,1,'queued'),
    (30,'Крепление',1,4,'printing'),
    (31,'Логотип',2,5,'queued'),
    (32,'Корпус',1,3,'cancelled'),
    (33,'Ручка',1,2,'queued'),
    (34,'Шайба',4,1,'completed'),
    (35,'Подставка',1,5,'printing'),
    (36,'Крышка',1,2,'queued'),
    (37,'Шестерня',1,2,'completed'),
    (38,'Кронштейн',1,3,'cancelled'),
    (39,'Ролик',1,4,'queued'),
    (40,'Макет',1,1,'completed'),
    (41,'Зажим',2,2,'completed');
INSERT INTO print_attempts VALUES
    (1,27,2,'000081','completed'), (2,27,2,'000082','cancelled'),
    (3,28,1,'0000C7','cancelled'), (4,28,1,'0000C8','cancelled'), (5,28,1,'0000C9','completed'),
    (6,30,1,'T006','printing'), (7,32,3,'T007','cancelled'),
    (8,34,2,'T008','completed'), (9,34,2,'T009','completed'),
    (10,34,2,'T010','completed'), (11,34,2,'T011','completed'),
    (12,35,3,'T012','printing'),
    (13,37,2,'T013','cancelled'), (14,37,2,'T014','completed'),
    (15,38,1,'T015','cancelled'), (16,38,1,'T016','cancelled'),
    (17,40,1,'T017','completed'),
    (18,41,3,'T018','completed'), (19,41,3,'T019','cancelled'), (20,41,3,'T020','completed');

REVOKE ALL ON TABLE printers, materials, requests, print_attempts FROM PUBLIC, anon, authenticated;
GRANT SELECT ON TABLE printers, materials, requests, print_attempts TO anon, authenticated;
ALTER TABLE printers ENABLE ROW LEVEL SECURITY;
CREATE POLICY read_demo ON printers FOR SELECT TO anon, authenticated USING (true);
ALTER TABLE materials ENABLE ROW LEVEL SECURITY;
CREATE POLICY read_demo ON materials FOR SELECT TO anon, authenticated USING (true);
ALTER TABLE requests ENABLE ROW LEVEL SECURITY;
CREATE POLICY read_demo ON requests FOR SELECT TO anon, authenticated USING (true);
ALTER TABLE print_attempts ENABLE ROW LEVEL SECURITY;
CREATE POLICY read_demo ON print_attempts FOR SELECT TO anon, authenticated USING (true);
COMMIT;
