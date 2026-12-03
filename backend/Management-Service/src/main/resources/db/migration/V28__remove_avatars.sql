-- Avatars are no longer part of the account or catalog model.
ALTER TABLE users
    DROP CONSTRAINT fk_users_selected_unlocked_avatar,
    DROP CONSTRAINT fk_users_selected_avatar,
    DROP COLUMN selected_avatar_id;

DROP TABLE user_avatars;
DROP TABLE avatars;
