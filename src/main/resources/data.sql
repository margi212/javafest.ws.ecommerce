INSERT INTO category (id, name, description, parent_id) VALUES
(1, 'Laptops',      'High-performance laptops for professionals', NULL),
(2, 'Smartphones',  'Latest generation smartphones',             NULL),
(3, 'Accessories',  'Cables, cases, and peripherals',            NULL),
(4, 'Tablets',      'Portable tablet devices',                   NULL),
(5, 'Audio',        'Headphones, speakers, and audio equipment', NULL),
(6, 'Gaming',       'Gaming laptops and peripherals',            1),
(7, 'Ultrabooks',   'Thin and light laptops',                    1),
(8, 'Android',      'Android smartphones',                       2),
(9, 'Foldables',    'Foldable screen smartphones',               2)
ON CONFLICT (id) DO NOTHING;

INSERT INTO brand (id, name, description, active) VALUES
(1, 'Dall', 'Laptops and accessories', TRUE),
(2, 'Sansong', 'Phones, tablets and foldables', TRUE),
(3, 'Sonny', 'Premium audio', TRUE),
(4, 'Appel', 'Phones, tablets and laptops', TRUE),
(5, 'Azus', 'Thin-and-light and gaming laptops', TRUE),
(6, 'Googel', 'Camera-first smartphones', TRUE),
(7, 'Ankor', 'Cables and chargers', TRUE),
(8, 'JBX', 'Portable speakers', TRUE),
(9, 'Belkyn', 'Charging cables and accessories', TRUE),
(10, 'Nuthing', 'Everyday earbuds', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_user (id, email, password_hash, first_name, last_name, phone, role, provider, verified, active) VALUES
(1,  'aarav.sharma@example.com',  'seeded_dummy_password_hash', 'Aarav', 'Sharma', '+919820000001', 'CUSTOMER', 'LOCAL',    TRUE,  TRUE),
(2,  'priya.patel@example.com',    'seeded_dummy_password_hash', 'Priya', 'Patel', '+919820000002', 'CUSTOMER', 'LOCAL',    TRUE,  TRUE),
(3,  'rohan.mehta@example.com',  'seeded_dummy_password_hash', 'Rohan', 'Mehta', '+919820000003', 'CUSTOMER', 'LOCAL',    TRUE,  TRUE),
(4,  'ananya.iyer@example.com',   'seeded_dummy_password_hash', 'Ananya', 'Iyer', '+919820000004', 'CUSTOMER', 'LOCAL',    FALSE, TRUE),
(5,  'vikram.singh@example.com',   'seeded_dummy_password_hash', 'Vikram', 'Singh', '+919820000005', 'CUSTOMER', 'GOOGLE',   TRUE,  TRUE),
(6,  'seller1@example.com','seeded_dummy_password_hash', 'Suresh', 'Reddy', '+919820000006', 'SELLER',   'LOCAL',    TRUE,  TRUE),
(7,  'seller2@example.com','seeded_dummy_password_hash', 'Meera', 'Nair', '+919820000007', 'SELLER',   'LOCAL',    TRUE,  TRUE),
(8,  'admin@example.com',  'seeded_dummy_password_hash', 'Admin', 'User', '+919820000008', 'ADMIN',    'LOCAL',    TRUE,  TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO address (id, user_id, label, line1, city, state, postal_code, country, is_default) VALUES
(1, 1, 'HOME', '14 Linking Road, Bandra West', 'Mumbai', 'Maharashtra', '400050', 'IN', TRUE),
(2, 1, 'WORK', 'Plot 5, Hinjewadi Phase 1', 'Pune', 'Maharashtra', '411057', 'IN', FALSE),
(3, 2, 'HOME', '22 Koramangala 4th Block', 'Bengaluru', 'Karnataka', '560034', 'IN', TRUE),
(4, 3, 'HOME', '7 Connaught Place, Block A', 'New Delhi', 'Delhi', '110001', 'IN', TRUE),
(5, 5, 'HOME', '18 Anna Salai, Teynampet', 'Chennai', 'Tamil Nadu', '600018', 'IN', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO product (id, sku, name, description, price, stock_quantity, version, category_id, brand_id, avg_rating, review_count, active) VALUES
(1, 'LAPTOP-X1', 'Dall XPZ 13 Laptop', '13.4-inch laptop, 32GB RAM, 1TB SSD', 129999.99, 50, 0, 1, 1, 4.50, 12, TRUE),
(2, 'LAPTOP-X2', 'Azus Zenbok 14 OLED Laptop', '14-inch OLED display, 16GB RAM, 512GB SSD, thin and light', 99999.99, 30, 0, 7, 5, 4.20, 8, TRUE),
(3, 'PHONE-S24', 'Sansong Galaxi S24 Ultra', '12GB RAM, 256GB, 200MP camera', 119999.99, 75, 0, 8, 2, 4.70, 23, TRUE),
(4, 'PHONE-P15', 'Googel Pixle 9 Pro', '12GB RAM, 128GB, AI-enhanced camera', 89999.99, 60, 0, 8, 6, 4.40, 15, TRUE),
(5, 'TABLET-T10', 'Appel iPed Air 11-inch', '11-inch bright display, fast chip, 128GB', 54999.99, 40, 0, 4, 4, 4.10, 7, TRUE),
(6, 'CABLE-USB4', 'Ankor USB4 40Gbps Cable 2m', '40Gbps data, 240W charging', 1999.99, 200, 0, 3, 7, 4.80, 45, TRUE),
(7, 'CASE-X1', 'Dall XPZ 13 Leather Sleeve', 'Full-grain leather, slim profile', 3999.99, 150, 0, 3, 1, 4.30, 5, TRUE),
(8, 'HEADSET-N70', 'Sonny WH-1000XN5 Headphones', 'Noise cancelling, 30h battery, Bluetooth 5.3', 24999.99, 80, 0, 5, 3, 4.60, 18, TRUE),
(9, 'SPEAKER-BT1', 'JBX Flip 6 Bluetooth Speaker', 'Waterproof, 360 degree sound, 12h playtime', 7999.99, 120, 0, 5, 8, 4.20, 11, TRUE),
(10, 'LAPTOP-GAMER', 'Azus ROX Strix G17 Gaming Laptop', 'High-end graphics card, 32GB RAM, 2TB SSD', 249999.99, 15, 0, 6, 5, 4.90, 6, TRUE),
(11, 'PHONE-FOLD4', 'Sansong Galaxi Z Fold5', 'Foldable 7.6-inch display, 12GB RAM, 512GB', 164999.99, 20, 0, 9, 2, 4.30, 4, TRUE),
(12, 'TABLET-S9', 'Sansong Galaxi Tab S9', '11-inch AMOLED display, stylus included, 8GB RAM', 64999.99, 35, 0, 4, 2, 4.50, 9, TRUE),
(13, 'CABLE-MFI', 'Belkyn Braided Charging Cable 3-Pack', 'Fast charging, braided nylon, 1m', 1499.99, 300, 0, 3, 9, 4.00, 32, TRUE),
(14, 'HEADSET-B50', 'Nuthing Ear (2) Earbuds', 'Noise cancelling earbuds, 36h battery with case', 9999.99, 90, 0, 5, 10, 4.10, 14, TRUE),
(15, 'LAPTOP-AIR', 'Appel MacBuk Air 15-inch Laptop', '16GB unified memory, 512GB SSD, all-day battery', 159999.99, 25, 0, 7, 4, 4.80, 21, TRUE),
(16, 'BUNDLE-PRO',   'ProProProProProProProProProProProPro!', 'Pro bundle promo listing',             4999.99,   10,  0, 3, 1, 3.50,  1, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO product_variant (id, product_id, sku, size, color, storage, additional_price, stock_quantity) VALUES
(1,  3, 'PHONE-S24-128-BLK', NULL,  'Black',  '128GB',   0.00,   20),
(2,  3, 'PHONE-S24-256-BLK', NULL,  'Black',  '256GB',   0.00,   25),
(3,  3, 'PHONE-S24-512-BLK', NULL,  'Black',  '512GB', 10000.00,   10),
(4,  3, 'PHONE-S24-256-WHT', NULL,  'White',  '256GB',   0.00,   20),
(5,  4, 'PHONE-P15-128-OBD', NULL,  'Obsidian','128GB',   0.00,   30),
(6,  4, 'PHONE-P15-256-OBD', NULL,  'Obsidian','256GB',  5000.00,   15),
(7,  4, 'PHONE-P15-128-HAZ', NULL,  'Hazel',  '128GB',   0.00,   15),
(8,  1, 'LAPTOP-X1-16-512',  NULL,  'Silver', '512GB', -20000.00,  20),
(9,  1, 'LAPTOP-X1-32-1TB',  NULL,  'Silver', '1TB',     0.00,   20),
(10, 1, 'LAPTOP-X1-32-2TB',  NULL,  'Silver', '2TB',   20000.00,   10)
ON CONFLICT (id) DO NOTHING;

INSERT INTO product_review (id, product_id, user_id, rating, title, body, verified_purchase, created_at) VALUES
(1,  1, 1, 5, 'Excellent laptop',          'Delivered to Mumbai in 2 days. Best laptop I have used. Fast and reliable.',     TRUE,  CURRENT_TIMESTAMP - INTERVAL '5 days'),
(2,  3, 2, 4, 'Great phone overall',       'Camera is outstanding. Battery could be better. Easy EMI on my credit card.',       TRUE,  CURRENT_TIMESTAMP - INTERVAL '3 days'),
(3,  8, 3, 5, 'Outstanding headphones',    'ANC works perfectly on the Mumbai local. Sound quality is superb.',         TRUE,  CURRENT_TIMESTAMP - INTERVAL '7 days'),
(4,  10,1, 5, 'Best gaming laptop',        'The graphics card handles everything at max settings.',          FALSE, CURRENT_TIMESTAMP - INTERVAL '1 day'),
(5,  5, 2, 4, 'Good tablet for the price', 'The display is vivid. Slightly heavy. Good value during the sale.',              TRUE,  CURRENT_TIMESTAMP - INTERVAL '10 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO orders (id, order_reference, customer_id, user_id, status, total_amount, discount_amount, tax_amount, shipping_amount, created_at, updated_at) VALUES
(1, 'ORD-SEED-0001', 'cust-aarav',   1, 'DELIVERED',  133999.97, 0.00,  20440.67, 0.00,   CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '6 days'),
(2, 'ORD-SEED-0002', 'cust-priya',     2, 'SHIPPED',    129999.98, 0.00,  19830.51, 99.00,   CURRENT_TIMESTAMP - INTERVAL '4 days',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
(3, 'ORD-SEED-0003', 'cust-rohan',   3, 'CONFIRMED',  91499.98,  0.00,  13957.62, 0.00,   CURRENT_TIMESTAMP - INTERVAL '2 days',  CURRENT_TIMESTAMP - INTERVAL '2 days'),
(4, 'ORD-SEED-0004', 'cust-ananya',    4, 'PENDING',    249999.99, 0.00,  38135.59, 0.00,   CURRENT_TIMESTAMP - INTERVAL '3 hours', CURRENT_TIMESTAMP - INTERVAL '3 hours'),
(5, 'ORD-SEED-0005', 'cust-vikram',    5, 'CANCELLED',  24999.99,  0.00,   3813.56, 99.00,   CURRENT_TIMESTAMP - INTERVAL '7 days',  CURRENT_TIMESTAMP - INTERVAL '7 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO order_item (id, order_id, product_id, quantity, unit_price) VALUES
(1, 1, 1, 1, 129999.99),
(2, 1, 6, 2, 1999.99),
(3, 2, 3, 1, 119999.99),
(4, 2, 14, 1, 9999.99),
(5, 3, 4, 1, 89999.99),
(6, 3, 13, 1, 1499.99),
(7, 4, 10, 1, 249999.99),
(8, 5, 8, 1, 24999.99)
ON CONFLICT (id) DO NOTHING;

INSERT INTO payment_record (id, order_reference, idempotency_key, amount, currency, gateway_transaction_id, payment_method, status, retry_count, created_at) VALUES
(1, 'ORD-SEED-0001', 'idem-seed-0001', 133999.97, 'INR', 'gw-txn-0001', 'UPI', 'CAPTURED',   0, CURRENT_TIMESTAMP - INTERVAL '10 days'),
(2, 'ORD-SEED-0002', 'idem-seed-0002', 129999.98, 'INR', 'gw-txn-0002', 'CARD', 'CAPTURED',   0, CURRENT_TIMESTAMP - INTERVAL '4 days'),
(3, 'ORD-SEED-0003', 'idem-seed-0003', 91499.98, 'INR', 'gw-txn-0003', 'UPI',  'AUTHORISED', 1, CURRENT_TIMESTAMP - INTERVAL '2 days'),
(4, 'ORD-SEED-0005', 'idem-seed-0005', 24999.99, 'INR', 'gw-txn-0005', 'NETBANKING', 'REFUNDED',   0, CURRENT_TIMESTAMP - INTERVAL '7 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO cart (id, session_id, customer_id, total_amount, applied_coupon, applied_discount_rate, expires_at, created_at) VALUES
(1, 'sess-seed-0001', 'cust-suresh', 126999.97, NULL,        0.0000, CURRENT_TIMESTAMP + INTERVAL '1 day',  CURRENT_TIMESTAMP - INTERVAL '1 hour'),
(2, 'sess-seed-0002', 'cust-meera', 49499.99,  'WELCOME10', 0.1000, CURRENT_TIMESTAMP + INTERVAL '1 day',  CURRENT_TIMESTAMP - INTERVAL '30 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO cart_item (id, cart_id, product_id, quantity, reserved_price, saved_for_later) VALUES
(1, 1, 2, 1, 99999.99, FALSE),
(2, 1, 8, 1, 24999.99, FALSE),
(3, 1, 6, 1, 1999.99, FALSE),
(4, 2, 5, 1, 54999.99, FALSE),
(5, 2, 9, 1, 7999.99, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO wishlist (id, user_id, product_id) VALUES
(1, 1, 10),
(2, 1, 3),
(3, 2, 1),
(4, 2, 11),
(5, 3, 8)
ON CONFLICT (id) DO NOTHING;

INSERT INTO coupon (id, code, description, discount_type, discount_value, min_order_amount, max_uses, current_uses, valid_from, valid_until, active) VALUES
(1, 'WELCOME10',  'Welcome 10% off first order',          'PERCENTAGE', 10.00,  0.00,   NULL,  42,   CURRENT_TIMESTAMP - INTERVAL '30 days', CURRENT_TIMESTAMP + INTERVAL '30 days',  TRUE),
(2, 'SAVE500',     'Save ₹500 on orders over ₹5,000',         'FIXED',      500.00, 5000.00, 1000,  156,  CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP + INTERVAL '14 days',  TRUE),
(3, 'FLASH50',    '50% off during flash sale',            'PERCENTAGE', 50.00,  0.00,   200,   0,    CURRENT_TIMESTAMP + INTERVAL '1 day',   CURRENT_TIMESTAMP + INTERVAL '2 days',   TRUE),
(4, 'REFER15',    'Referral 15% discount',                'PERCENTAGE', 15.00, 500.00,  NULL,  8,    CURRENT_TIMESTAMP - INTERVAL '60 days', CURRENT_TIMESTAMP + INTERVAL '60 days',  TRUE),
(5, 'EXPIRED5',   'Old 5% summer sale',                   'PERCENTAGE', 5.00,   0.00,   500,   500,  CURRENT_TIMESTAMP - INTERVAL '90 days', CURRENT_TIMESTAMP - INTERVAL '1 day',    FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO notification (id, user_id, type, channel, title, body, ref_type, ref_id, read) VALUES
(1, 1, 'ORDER_CONFIRMED',  'EMAIL',  'Your order has been confirmed',   'Order ORD-SEED-0001 has been confirmed and is being processed.', 'ORDER', 'ORD-SEED-0001', TRUE),
(2, 1, 'ORDER_DELIVERED',  'EMAIL',  'Your order has been delivered',   'Order ORD-SEED-0001 was delivered successfully.',                'ORDER', 'ORD-SEED-0001', TRUE),
(3, 2, 'ORDER_SHIPPED',    'SMS',    'Your order is on its way',        'Order ORD-SEED-0002 has been shipped. ETA: 2 days.',             'ORDER', 'ORD-SEED-0002', FALSE),
(4, 2, 'PROMO',            'IN_APP', 'Special offer just for you',      'Use code SAVE500 and save ₹500 on your next purchase.',            NULL,    NULL,            FALSE),
(5, 3, 'ORDER_CONFIRMED',  'EMAIL',  'Your order has been confirmed',   'Order ORD-SEED-0003 has been confirmed.',                        'ORDER', 'ORD-SEED-0003', FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO seller (id, user_id, store_name, description, status) VALUES
(1, 6, 'Bharat Tech Bazaar',   'Premium tech products at great prices',    'APPROVED'),
(2, 7, 'Desi Gadget Hub',     'All your gadget needs under one roof',     'APPROVED')
ON CONFLICT (id) DO NOTHING;

INSERT INTO flash_sale (id, name, product_id, sale_price, quantity_limit, starts_at, ends_at, active) VALUES
(1, 'Mega Phone Sale',    3, 89999.99,  50, CURRENT_TIMESTAMP + INTERVAL '1 day',  CURRENT_TIMESTAMP + INTERVAL '2 days',  TRUE),
(2, 'Laptop Flash Deal', 10, 199999.99, 10, CURRENT_TIMESTAMP + INTERVAL '3 days', CURRENT_TIMESTAMP + INTERVAL '4 days',  TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO campaign (id, name, description, coupon_id, starts_at, ends_at, active) VALUES
(1, 'Summer Sale 2026',  'Big summer discounts on all electronics', 2, CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP + INTERVAL '14 days', TRUE),
(2, 'Flash Weekend',     'Weekend flash deals',                     3, CURRENT_TIMESTAMP + INTERVAL '1 day',  CURRENT_TIMESTAMP + INTERVAL '3 days',  TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO referral (id, referrer_id, referred_email, coupon_id, status) VALUES
(1, 1, 'newuser1@example.com', 4, 'COMPLETED'),
(2, 2, 'newuser2@example.com', 4, 'PENDING'),
(3, 3, 'newuser3@example.com', 4, 'PENDING')
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('category', 'id'),       (SELECT MAX(id) FROM category));
SELECT setval(pg_get_serial_sequence('brand', 'id'),          (SELECT MAX(id) FROM brand));
SELECT setval(pg_get_serial_sequence('app_user', 'id'),       (SELECT MAX(id) FROM app_user));
SELECT setval(pg_get_serial_sequence('address', 'id'),        (SELECT MAX(id) FROM address));
SELECT setval(pg_get_serial_sequence('product', 'id'),        (SELECT MAX(id) FROM product));
SELECT setval(pg_get_serial_sequence('product_variant', 'id'),(SELECT MAX(id) FROM product_variant));
SELECT setval(pg_get_serial_sequence('product_review', 'id'), (SELECT MAX(id) FROM product_review));
SELECT setval(pg_get_serial_sequence('orders', 'id'),         (SELECT MAX(id) FROM orders));
SELECT setval(pg_get_serial_sequence('order_item', 'id'),     (SELECT MAX(id) FROM order_item));
SELECT setval(pg_get_serial_sequence('payment_record', 'id'), (SELECT MAX(id) FROM payment_record));
SELECT setval(pg_get_serial_sequence('cart', 'id'),           (SELECT MAX(id) FROM cart));
SELECT setval(pg_get_serial_sequence('cart_item', 'id'),      (SELECT MAX(id) FROM cart_item));
SELECT setval(pg_get_serial_sequence('wishlist', 'id'),       (SELECT MAX(id) FROM wishlist));
SELECT setval(pg_get_serial_sequence('coupon', 'id'),         (SELECT MAX(id) FROM coupon));
SELECT setval(pg_get_serial_sequence('notification', 'id'),   (SELECT MAX(id) FROM notification));
SELECT setval(pg_get_serial_sequence('seller', 'id'),         (SELECT MAX(id) FROM seller));
SELECT setval(pg_get_serial_sequence('flash_sale', 'id'),     (SELECT MAX(id) FROM flash_sale));
SELECT setval(pg_get_serial_sequence('campaign', 'id'),       (SELECT MAX(id) FROM campaign));
SELECT setval(pg_get_serial_sequence('referral', 'id'),       (SELECT MAX(id) FROM referral));
