-- Выполняйте по одному в учебной базе.
SELECT * FROM requests WHERE id = 27;
SELECT r.part_name, r.quantity, p.code, a.job_id, a.status
FROM requests AS r JOIN print_attempts AS a ON a.request_id = r.id
JOIN printers AS p ON a.printer_id = p.id WHERE r.id = 27 ORDER BY a.id;
SELECT status, COUNT(*) AS total FROM requests GROUP BY status ORDER BY status;
SELECT * FROM requests WHERE status = 'queued' ORDER BY id;
