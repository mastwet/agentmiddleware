package pro.robomaster.aimiddleware.sync;

import java.util.Date;

/**
 * @author mastwet@undifine foundation
 */
public class SyncLog {
    private Long endpointId;
    private Date timestamp;
    private int rowCount;
    private String status;

    public SyncLog(Long endpointId, Date timestamp, int rowCount, String status) {
        this.endpointId = endpointId;
        this.timestamp = timestamp;
        this.rowCount = rowCount;
        this.status = status;
    }

    public Long getEndpointId() { return endpointId; }
    public Date getTimestamp() { return timestamp; }
    public int getRowCount() { return rowCount; }
    public String getStatus() { return status; }
}
