/* Closed leads remain queryable with their final outcome and activity history. */
ALTER TABLE dbo.leads DROP CONSTRAINT CK_leads_queue_bucket;
GO

ALTER TABLE dbo.leads
    ADD CONSTRAINT CK_leads_queue_bucket
        CHECK (queue_bucket IN ('FRESH_LEADS', 'COLD_CALLS', 'PREVIOUS_CAMPAIGNS', 'CONVERTED', 'DISQUALIFIED'));
GO
