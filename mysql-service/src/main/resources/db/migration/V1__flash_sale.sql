CREATE TABLE product (
    id BIGINT PRIMARY KEY,
    stock INT NOT NULL CHECK (stock >= 0)
);

CREATE TABLE sale_order (
    id VARCHAR(36) PRIMARY KEY,
    product_id BIGINT NOT NULL,
    customer VARCHAR(100) NOT NULL,
    FOREIGN KEY (product_id) REFERENCES product(id)
);

INSERT INTO product (id, stock) VALUES (1, 10);
