-- Jeu de données FICTIF. Mot de passe de tous les comptes : password123
-- (password_hash = SHA-256("foodloop:" + mot_de_passe) ; en production utiliser BCrypt/Argon2)
INSERT INTO users (id, full_name, email, password_hash, role, organization, phone, address, verified) VALUES
 (1, 'Admin FoodLoop',  'admin@foodloop.tn',    '925e62f4982265c076fb836525f72de1fd856dbb8f1c5c3cbb56386fb1e1adb7', 'ADMIN',       'FoodLoop',            '70000000', 'Sfax',               TRUE),
 (2, 'Karim Ben Salah', 'primeur@foodloop.tn',  '925e62f4982265c076fb836525f72de1fd856dbb8f1c5c3cbb56386fb1e1adb7', 'MERCHANT',    'Primeur Bio Sfax',    '74111111', 'Route Tunis km 3',   TRUE),
 (3, 'Sonia Trabelsi',  'boulanger@foodloop.tn','925e62f4982265c076fb836525f72de1fd856dbb8f1c5c3cbb56386fb1e1adb7', 'MERCHANT',    'Boulangerie El Baraka','74222222', 'Avenue Habib Bourguiba',TRUE),
 (4, 'Mounir Gharbi',   'espoir@foodloop.tn',   '925e62f4982265c076fb836525f72de1fd856dbb8f1c5c3cbb56386fb1e1adb7', 'ASSOCIATION', 'Association Espoir',  '74333333', 'Sfax Médina',        TRUE),
 (5, 'Leila Chaabane',  'entraide@foodloop.tn', '925e62f4982265c076fb836525f72de1fd856dbb8f1c5c3cbb56386fb1e1adb7', 'ASSOCIATION', 'Association Entraide','74444444', 'Sakiet Ezzit',      FALSE);

INSERT INTO categories (id, name, description) VALUES
 (1, 'Fruits', 'Fruits frais'),
 (2, 'Légumes', 'Légumes frais'),
 (3, 'Boulangerie', 'Pains et viennoiseries'),
 (4, 'Produits laitiers', 'Chaîne du froid obligatoire'),
 (5, 'Plats préparés', 'Plats cuisinés'),
 (6, 'Épicerie', 'Produits secs');

INSERT INTO food_offers (id, merchant_id, category_id, title, description, quantity_total, quantity_available, unit, pickup_deadline, storage_info, status) VALUES
 (1, 2, 1, 'Paniers de fruits', 'Fruits de saison légèrement abîmés mais comestibles', 20, 20, 'panier', TIMESTAMPADD(HOUR, 8, NOW()),  'Conserver au frais', 'AVAILABLE'),
 (2, 3, 3, 'Pain de la veille', 'Baguettes invendues du jour',                         35, 35, 'unité',  TIMESTAMPADD(HOUR, 1, NOW()),  'Température ambiante', 'AVAILABLE'),
 (3, 2, 2, 'Légumes de saison', 'Cageots de légumes variés',                            45, 30, 'kg',     TIMESTAMPADD(DAY, 2, NOW()),   'Lieu frais et sec', 'AVAILABLE'),
 (4, 3, 4, 'Yaourts proches de la date', 'Date limite de consommation dans 3 jours',    8,  8,  'unité',  TIMESTAMPADD(HOUR, 20, NOW()), 'Chaîne du froid (0-4 °C)', 'AVAILABLE');

INSERT INTO donation_requests (id, offer_id, association_id, quantity_requested, message, status, soap_code, processed_at) VALUES
 (1, 3, 4, 15, 'Pour la distribution de jeudi', 'ACCEPTED', 'OK', NOW());

INSERT INTO status_history (entity_type, entity_id, old_status, new_status, changed_by) VALUES
 ('REQUEST', 1, NULL, 'PENDING', 4),
 ('REQUEST', 1, 'PENDING', 'ACCEPTED', 2);

INSERT INTO notifications (user_id, title, message) VALUES
 (4, 'Demande acceptée', 'Votre demande pour « Légumes de saison » a été acceptée.');
