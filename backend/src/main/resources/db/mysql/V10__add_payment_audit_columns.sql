ALTER TABLE payment
    ADD COLUMN created_by_user_id BIGINT,
    ADD COLUMN updated_by_user_id BIGINT,
    ADD CONSTRAINT fk_payment__created_by_user FOREIGN KEY (created_by_user_id) REFERENCES user_account (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_payment__updated_by_user FOREIGN KEY (updated_by_user_id) REFERENCES user_account (id) ON DELETE SET NULL;
