INSERT INTO tb_category (name) VALUES
('Eletrônicos'),
('Vestuário'),
('Acessórios');

INSERT INTO tb_products (name, description, price, category_id)
SELECT 'Fone Bluetooth', 'Fone sem fio para uso diário.', 149.90, id
FROM tb_category WHERE name = 'Eletrônicos';

INSERT INTO tb_products (name, description, price, category_id)
SELECT 'Camiseta Básica', 'Camiseta de algodão em cores variadas.', 59.90, id
FROM tb_category WHERE name = 'Vestuário';

INSERT INTO tb_products (name, description, price, category_id)
SELECT 'Mochila Urbana', 'Mochila para trabalho, estudo e uso cotidiano.', 129.90, id
FROM tb_category WHERE name = 'Acessórios';
