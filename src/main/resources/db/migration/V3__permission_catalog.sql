INSERT INTO permissions (id, code, description) VALUES
(gen_random_uuid(), 'ASSET_READ', 'View assets'),
(gen_random_uuid(), 'ASSET_WRITE', 'Create or modify assets'),
(gen_random_uuid(), 'ENGAGEMENT_APPROVE', 'Approve penetration testing engagements'),
(gen_random_uuid(), 'ENGAGEMENT_WRITE', 'Create or modify engagements'),
(gen_random_uuid(), 'SCAN_EXECUTE', 'Queue and execute authorised scans'),
(gen_random_uuid(), 'FINDING_READ', 'View security findings'),
(gen_random_uuid(), 'FINDING_WRITE', 'Create or modify security findings'),
(gen_random_uuid(), 'EVIDENCE_READ', 'Access security evidence'),
(gen_random_uuid(), 'EVIDENCE_WRITE', 'Upload security evidence'),
(gen_random_uuid(), 'REPORT_GENERATE', 'Generate security reports'),
(gen_random_uuid(), 'ADMINISTRATE', 'Perform platform administrative operations')
ON CONFLICT (code) DO NOTHING;
