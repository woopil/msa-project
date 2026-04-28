WITH new_member AS (
    INSERT INTO members (
        id,
        login_id,
        password,
        role,
        status,
        suspended_at,
        suspension_reason,
        deleted_at,
        created_at,
        updated_at
    ) VALUES (
        nextval('members_seq'),
        'admin',
        '$2a$10$m2c8KjJh1OeXXwdducxp.exXeu4n15eNbSUBWLa1sYt2Lbvgzj1Pm',
        'ADMIN',
        'ACTIVE',
        NULL,
        NULL,
        NULL,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
    RETURNING id
)
INSERT INTO member_profile (
    id,
    member_id,
    name,
    email,
    created_at,
    updated_at
)
SELECT
    nextval('member_profile_seq'),
    id,
    '관리자',
    'admin@iway.com',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM new_member;

WITH new_member AS (
    INSERT INTO members (
        id,
        login_id,
        password,
        role,
        status,
        suspended_at,
        suspension_reason,
        deleted_at,
        created_at,
        updated_at
    ) VALUES (
        nextval('members_seq'),
        'manager',
        '$2a$10$m2c8KjJh1OeXXwdducxp.exXeu4n15eNbSUBWLa1sYt2Lbvgzj1Pm',
        'MANAGER',
        'ACTIVE',
        NULL,
        NULL,
        NULL,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
    RETURNING id
)
INSERT INTO member_profile (
    id,
    member_id,
    name,
    email,
    created_at,
    updated_at
)
SELECT
    nextval('member_profile_seq'),
    id,
    '매니저',
    'manager@iway.com',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM new_member;

WITH new_member AS (
    INSERT INTO members (
        id,
        login_id,
        password,
        role,
        status,
        suspended_at,
        suspension_reason,
        deleted_at,
        created_at,
        updated_at
    ) VALUES (
        nextval('members_seq'),
        'user',
        '$2a$10$m2c8KjJh1OeXXwdducxp.exXeu4n15eNbSUBWLa1sYt2Lbvgzj1Pm',
        'USER',
        'ACTIVE',
        NULL,
        NULL,
        NULL,
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    )
    RETURNING id
)
INSERT INTO member_profile (
    id,
    member_id,
    name,
    email,
    created_at,
    updated_at
)
SELECT
    nextval('member_profile_seq'),
    id,
    '일반회원',
    'user@iway.com',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM new_member;
