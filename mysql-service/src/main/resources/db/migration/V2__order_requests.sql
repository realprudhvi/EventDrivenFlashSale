CREATE TABLE order_request (
    customer VARCHAR(100) NOT NULL,
    request_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (customer, request_key)
);
