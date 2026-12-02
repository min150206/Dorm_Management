-- ACCOUNT---------------------------------------------------
CREATE TABLE IF NOT EXISTS account (
    account_id SERIAL PRIMARY KEY,

    username VARCHAR(20) NOT NULL
    CONSTRAINT uq_account_username UNIQUE,

    password VARCHAR(255) NOT NULL,

    role VARCHAR(20) NOT NULL
    CONSTRAINT chk_account_role
    CHECK (role IN ('ADMIN', 'STUDENT', 'STAFF')),
    
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- STUDENT---------------------------------------------------
CREATE TABLE IF NOT EXISTS student (
    student_id VARCHAR(10) PRIMARY KEY,

    account_id INTEGER
    CONSTRAINT uq_student_account UNIQUE
    CONSTRAINT fk_student_account REFERENCES account(account_id),

    email VARCHAR(255) NOT NULL
    CONSTRAINT uq_student_email UNIQUE,

    full_name VARCHAR(255) NOT NULL,

    phone VARCHAR(10) NOT NULL,

    gender VARCHAR(10) NOT NULL
    CONSTRAINT chk_student_gender
    CHECK (gender IN ('MALE', 'FEMALE'))
);
-- ROOM TYPE------------------------------------------------------
CREATE TABLE IF NOT EXISTS room_type (
    room_type_id SERIAL PRIMARY KEY,

    type_name VARCHAR(50) NOT NULL
    CONSTRAINT uq_room_type_name UNIQUE,

    capacity INTEGER NOT NULL
    CONSTRAINT chk_room_type_capacity
    CHECK (capacity > 0),

    price BIGINT NOT NULL
    CONSTRAINT chk_room_type_price
    CHECK (price >= 0)
);

-- ROOM---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS room (
    room_id SERIAL PRIMARY KEY,

    room_type_id INTEGER NOT NULL
    CONSTRAINT fk_room_room_type
    REFERENCES room_type(room_type_id),

    room_number VARCHAR(20) NOT NULL,

    building VARCHAR(20) NOT NULL,
    
    room_gender VARCHAR(10) NOT NULL
    CONSTRAINT chk_room_gender
    CHECK (room_gender IN ('MALE', 'FEMALE')),

    current_occupancy INTEGER NOT NULL DEFAULT 0
    CONSTRAINT chk_room_current_occupancy
    CHECK (current_occupancy >= 0),

    room_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
    CONSTRAINT chk_room_status
    CHECK (room_status IN ('AVAILABLE', 'FULL', 'MAINTENANCE')),

    CONSTRAINT uq_room_building_number
    UNIQUE (building, room_number)
);

-- CONTRACT---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS contract (
    contract_id SERIAL PRIMARY KEY,

    student_id VARCHAR(10) NOT NULL
    CONSTRAINT fk_contract_student
    REFERENCES student(student_id),

    room_id INTEGER NOT NULL
    CONSTRAINT fk_contract_room
    REFERENCES room(room_id),

    start_date DATE NOT NULL,

    end_date DATE NOT NULL
    CONSTRAINT chk_contract_dates
    CHECK (end_date > start_date),

    contract_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
    CONSTRAINT chk_contract_status
    CHECK (contract_status IN ('ACTIVE', 'EXPIRED', 'TERMINATED'))
);

-- REQUEST---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS request (
    request_id SERIAL PRIMARY KEY,

    student_id VARCHAR(10) NOT NULL
        CONSTRAINT fk_request_student
            REFERENCES student(student_id),

    room_id INTEGER NOT NULL
    CONSTRAINT fk_request_room
    REFERENCES room(room_id),

    request_type VARCHAR(20) NOT NULL DEFAULT 'REPAIR'
    CONSTRAINT chk_request_type
    CHECK (request_type IN ('REPAIR', 'ROOM_CHANGE', 'CHECK_OUT')),

    title VARCHAR(255) NOT NULL,

    description TEXT NOT NULL,

    request_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
    CONSTRAINT chk_request_status
    CHECK (request_status IN ('PENDING', 'PROCESSING', 'RESOLVED', 'REJECTED')),
 
    requested_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    resolved_time TIMESTAMP,

    resolved_by INTEGER
    CONSTRAINT fk_request_resolved_by
    REFERENCES account(account_id)
);

-- INVOICE---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS invoice (
    invoice_id SERIAL PRIMARY KEY,

    contract_id INTEGER NOT NULL
    CONSTRAINT fk_invoice_contract
    REFERENCES contract(contract_id),

    title VARCHAR(255) NOT NULL,

    fee BIGINT NOT NULL
    CONSTRAINT chk_invoice_fee
    CHECK (fee >= 0),

    invoice_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID'
    CONSTRAINT chk_invoice_status
    CHECK (invoice_status IN ('UNPAID', 'PENDING_CONFIRMATION', 'PAID')),

    paid_time TIMESTAMP
);
