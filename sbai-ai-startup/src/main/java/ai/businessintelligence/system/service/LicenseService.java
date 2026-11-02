package ai.businessintelligence.system.service;

import ai.businessintelligence.system.entity.License;
import ai.businessintelligence.system.dao.LicenseDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LicenseService {
    @Autowired private LicenseDao licenseDao;
    public java.util.List<License> list() { return java.util.Collections.singletonList(check()); }
    public License check() { License l = licenseDao.findFirst(); if (l == null) { l = new License(); l.setEdition("community"); l.setActive(1); } return l; }
    public License validate(License l) { if (l.getExpiry() != null && l.getExpiry().isBefore(java.time.LocalDate.now())) l.setActive(0); return l; }
}
