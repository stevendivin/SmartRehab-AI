CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(80)  NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT users_role_check CHECK (role IN ('PATIENT', 'THERAPIST')),
    CONSTRAINT users_email_lower_check CHECK (email = lower(email))
);

CREATE UNIQUE INDEX users_email_uk ON users (email);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX refresh_tokens_hash_uk ON refresh_tokens (token_hash);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);

CREATE TABLE therapist_invitations (
    code         VARCHAR(12) PRIMARY KEY,
    therapist_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX therapist_invitations_therapist_idx ON therapist_invitations (therapist_id);

CREATE TABLE therapist_patient (
    therapist_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    patient_id   UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    linked_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (therapist_id, patient_id),
    CONSTRAINT therapist_patient_distinct CHECK (therapist_id <> patient_id)
);

CREATE INDEX therapist_patient_patient_idx ON therapist_patient (patient_id);

CREATE TABLE exercises (
    id   VARCHAR(32) PRIMARY KEY,
    name VARCHAR(80) NOT NULL
);

INSERT INTO exercises (id, name) VALUES
    ('knee_flexion', 'Flexion du genou'),
    ('arm_raise', 'Élévation du bras'),
    ('squat', 'Squat'),
    ('leg_raise', 'Élévation de jambe');

CREATE TABLE sessions (
    id               UUID PRIMARY KEY,
    patient_id       UUID             NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    exercise_id      VARCHAR(32)      NOT NULL REFERENCES exercises (id),
    side             VARCHAR(8)       NOT NULL,
    started_at       TIMESTAMPTZ      NOT NULL,
    duration_seconds INTEGER          NOT NULL,
    total_reps       INTEGER          NOT NULL,
    correct_reps     INTEGER          NOT NULL,
    incorrect_reps   INTEGER          NOT NULL,
    average_angle    DOUBLE PRECISION,
    created_at       TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT sessions_side_check CHECK (side IN ('left', 'right')),
    CONSTRAINT sessions_duration_check CHECK (duration_seconds >= 0),
    CONSTRAINT sessions_reps_check CHECK (
        total_reps >= 0
        AND correct_reps >= 0
        AND incorrect_reps >= 0
        AND correct_reps + incorrect_reps = total_reps
    ),
    CONSTRAINT sessions_angle_check CHECK (
        average_angle IS NULL OR (average_angle >= 0 AND average_angle <= 180)
    )
);

CREATE INDEX sessions_patient_started_idx ON sessions (patient_id, started_at DESC);