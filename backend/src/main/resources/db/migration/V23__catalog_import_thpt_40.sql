-- V2 imports may retain official THPT cutoffs on a 40-point scale.
-- Compatibility remains enforced by the scoring/comparison policy, not this storage bound.
ALTER TABLE programs DROP CONSTRAINT programs_check;
ALTER TABLE programs ADD CONSTRAINT programs_benchmark_range_check CHECK
 ((benchmark IS NULL AND benchmark_year IS NULL) OR
  (benchmark BETWEEN 0 AND 40 AND benchmark_year IS NOT NULL));
