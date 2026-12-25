-- One version of the product: the Free/Premium split is gone, so the
-- per-analysis domain tier and the PREMIUM_USER role go with it. (The
-- per-account AI allowance counters went too: V4, which added them, was
-- removed, so there is no V4 and nothing to drop here.)
ALTER TABLE parsed_profiles DROP COLUMN domain_tier;
UPDATE users SET role = 'USER' WHERE role = 'PREMIUM_USER';
-- "ai_engine_required" meant "the monthly allowance is spent"; that limit no
-- longer exists, so those analyses are simply re-run by "re-analyse".
