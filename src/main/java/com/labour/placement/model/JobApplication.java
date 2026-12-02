package com.labour.placement.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="applications", uniqueConstraints=@UniqueConstraint(name="uq_application_job_worker",columnNames={"requisition_id","labourer_id"}))
public class JobApplication {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="requisition_id",nullable=false) private Requisition requisition;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="labourer_id",nullable=false) private Labourer labourer;
    @Column(nullable=false,length=20) private String status="PENDING";
    @Column(nullable=false,length=20) @org.hibernate.annotations.ColumnDefault("'WORKER'") private String source="WORKER";
    @Column(length=500) private String message;
    @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="decided_at") private LocalDateTime decidedAt;
    protected JobApplication() {}
    public JobApplication(Requisition job, Labourer worker,String message) { this.requisition=job; this.labourer=worker; this.message=message; }
    public static JobApplication invitation(Requisition job, Labourer worker, String message) {
        JobApplication a=new JobApplication(job,worker,message);
        a.source="COMPANY"; a.status="INVITED"; return a;
    }
    public String getSource(){return source;}
    public Long getId(){return id;} public Requisition getRequisition(){return requisition;} public Labourer getLabourer(){return labourer;}
    public String getStatus(){return status;} public String getMessage(){return message;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getDecidedAt(){return decidedAt;}
    public void decide(String status){this.status=status;this.decidedAt=LocalDateTime.now();}
}
