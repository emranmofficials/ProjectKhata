package com.example.data.remote.supabase

import com.example.data.model.*

private inline fun <reified T : Enum<T>> safeEnum(raw: String, fallback: T): T {
    return try {
        enumValueOf<T>(raw)
    } catch (_: IllegalArgumentException) {
        fallback
    }
}

fun OrganizationEntity.toRemoteDto(remoteOrgId: String, ownerUserId: String) = RemoteOrganizationDto(
    id = remoteOrgId,
    ownerUserId = ownerUserId,
    uniqueCode = uniqueCode,
    contractorUniqueCode = contractorUniqueCode,
    name = name,
    address = address,
    phone = phone,
    contractorMobile = contractorMobile,
    contractorEmail = contractorEmail,
    contractorName = contractorName,
    logoPhotoUrl = logoPhotoUrl,
    contractorPhotoUrl = contractorPhotoUrl,
    defaultGeofenceMeters = defaultGeofenceMeters,
    showWorkerCountToClient = showWorkerCountToClient,
    isSetupComplete = isSetupComplete
)

fun RemoteOrganizationDto.toEntity(localOrgId: String = "org_1") = OrganizationEntity(
    id = localOrgId,
    uniqueCode = uniqueCode,
    contractorUniqueCode = contractorUniqueCode,
    name = name,
    address = address,
    phone = phone,
    contractorMobile = contractorMobile,
    contractorEmail = contractorEmail,
    contractorName = contractorName,
    logoPhotoUrl = logoPhotoUrl,
    contractorPhotoUrl = contractorPhotoUrl,
    defaultGeofenceMeters = defaultGeofenceMeters,
    showWorkerCountToClient = showWorkerCountToClient,
    isSetupComplete = isSetupComplete
)

fun ClientEntity.toRemoteDto(orgId: String) = RemoteClientDto(
    organizationId = orgId,
    id = id,
    name = name,
    mobile = mobile,
    email = email,
    address = address,
    profilePhotoUrl = profilePhotoUrl,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun RemoteClientDto.toEntity() = ClientEntity(
    id = id,
    name = name,
    mobile = mobile,
    email = email,
    address = address,
    profilePhotoUrl = profilePhotoUrl,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun DesignationEntity.toRemoteDto(orgId: String) = RemoteDesignationDto(
    organizationId = orgId,
    id = id,
    nameBengali = nameBengali,
    nameEnglish = nameEnglish,
    dailyWage = dailyWage,
    hourlyOvertimeRate = hourlyOvertimeRate,
    halfDayRatio = halfDayRatio
)

fun RemoteDesignationDto.toEntity() = DesignationEntity(
    id = id,
    nameBengali = nameBengali,
    nameEnglish = nameEnglish,
    dailyWage = dailyWage,
    hourlyOvertimeRate = hourlyOvertimeRate,
    halfDayRatio = halfDayRatio
)

fun ProjectEntity.toRemoteDto(orgId: String) = RemoteProjectDto(
    organizationId = orgId,
    id = id,
    name = name,
    type = type.name,
    status = status.name,
    siteAddress = siteAddress,
    latitude = latitude,
    longitude = longitude,
    geofenceRadiusMeters = geofenceRadiusMeters,
    clientId = clientId,
    totalEstimatedAreaOrValue = totalEstimatedAreaOrValue,
    unitRateOrMilestoneCount = unitRateOrMilestoneCount,
    startDate = startDate,
    projectCategory = projectCategory,
    materialScope = materialScope.name,
    laborBillingMode = laborBillingMode.name,
    laborPerHeadRate = laborPerHeadRate,
    laborSettlementStages = laborSettlementStages,
    buildingSpec = buildingSpec,
    projectNotes = projectNotes,
    expectedEndDate = expectedEndDate,
    estimatedBudget = estimatedBudget,
    advancePaymentAmount = advancePaymentAmount,
    milestoneTerms = milestoneTerms,
    dailyWorkerCountEstimate = dailyWorkerCountEstimate,
    overtimeHourlyRate = overtimeHourlyRate,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun RemoteProjectDto.toEntity() = ProjectEntity(
    id = id,
    name = name,
    type = safeEnum(type, ProjectType.CONTRACT),
    status = safeEnum(status, ProjectStatus.ACTIVE),
    siteAddress = siteAddress,
    latitude = latitude,
    longitude = longitude,
    geofenceRadiusMeters = geofenceRadiusMeters,
    clientId = clientId,
    totalEstimatedAreaOrValue = totalEstimatedAreaOrValue,
    unitRateOrMilestoneCount = unitRateOrMilestoneCount,
    startDate = startDate,
    projectCategory = projectCategory,
    materialScope = safeEnum(materialScope, MaterialScope.WITHOUT_MATERIALS),
    laborBillingMode = safeEnum(laborBillingMode, LaborBillingMode.NOT_APPLICABLE),
    laborPerHeadRate = laborPerHeadRate,
    laborSettlementStages = laborSettlementStages,
    buildingSpec = buildingSpec,
    projectNotes = projectNotes,
    expectedEndDate = expectedEndDate,
    estimatedBudget = estimatedBudget,
    advancePaymentAmount = advancePaymentAmount,
    milestoneTerms = milestoneTerms,
    dailyWorkerCountEstimate = dailyWorkerCountEstimate,
    overtimeHourlyRate = overtimeHourlyRate,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun WorkerEntity.toRemoteDto(orgId: String) = RemoteWorkerDto(
    organizationId = orgId,
    id = id,
    name = name,
    mobile = mobile,
    designationId = designationId,
    isSupervisor = isSupervisor,
    isActive = isActive,
    hasLoggedIn = hasLoggedIn,
    profilePhotoUrl = profilePhotoUrl,
    fatherName = fatherName,
    nidNumber = nidNumber,
    bloodGroup = bloodGroup,
    emergencyContactName = emergencyContactName,
    emergencyContactPhone = emergencyContactPhone,
    presentAddress = presentAddress,
    permanentAddress = permanentAddress,
    skillLevel = skillLevel,
    experienceYears = experienceYears,
    joiningDate = joiningDate,
    paymentMethodPreference = paymentMethodPreference,
    paymentAccountNumber = paymentAccountNumber,
    specialNotes = specialNotes,
    customDailyWage = customDailyWage,
    customHourlyOvertimeRate = customHourlyOvertimeRate,
    defaultPasswordRule = defaultPasswordRule,
    assignedProjectIds = assignedProjectIds,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun RemoteWorkerDto.toEntity() = WorkerEntity(
    id = id,
    name = name,
    mobile = mobile,
    designationId = designationId,
    isSupervisor = isSupervisor,
    isActive = isActive,
    hasLoggedIn = hasLoggedIn,
    profilePhotoUrl = profilePhotoUrl,
    fatherName = fatherName,
    nidNumber = nidNumber,
    bloodGroup = bloodGroup,
    emergencyContactName = emergencyContactName,
    emergencyContactPhone = emergencyContactPhone,
    presentAddress = presentAddress,
    permanentAddress = permanentAddress,
    skillLevel = skillLevel,
    experienceYears = experienceYears,
    joiningDate = joiningDate,
    paymentMethodPreference = paymentMethodPreference,
    paymentAccountNumber = paymentAccountNumber,
    specialNotes = specialNotes,
    customDailyWage = customDailyWage,
    customHourlyOvertimeRate = customHourlyOvertimeRate,
    defaultPasswordRule = defaultPasswordRule,
    assignedProjectIds = assignedProjectIds,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun DailyEntryEntity.toRemoteDto(orgId: String) = RemoteDailyEntryDto(
    organizationId = orgId,
    id = id,
    projectId = projectId,
    supervisorId = supervisorId,
    entryDate = entryDate,
    status = status.name,
    note = note,
    isBackdated = isBackdated,
    backdatedDays = backdatedDays,
    backdatedReason = backdatedReason,
    handoverFromSupervisorId = handoverFromSupervisorId,
    approvedAt = approvedAt,
    createdAt = createdAt
)

fun RemoteDailyEntryDto.toEntity() = DailyEntryEntity(
    id = id,
    projectId = projectId,
    supervisorId = supervisorId,
    entryDate = entryDate,
    status = safeEnum(status, DailyEntryStatus.SUBMITTED),
    note = note,
    isBackdated = isBackdated,
    backdatedDays = backdatedDays,
    backdatedReason = backdatedReason,
    handoverFromSupervisorId = handoverFromSupervisorId,
    approvedAt = approvedAt,
    createdAt = createdAt
)

fun AttendanceEntity.toRemoteDto(orgId: String) = RemoteAttendanceDto(
    organizationId = orgId,
    id = id,
    dailyEntryId = dailyEntryId,
    projectId = projectId,
    workerId = workerId,
    attendanceDate = attendanceDate,
    status = status.name,
    overtimeHours = overtimeHours,
    latitude = latitude,
    longitude = longitude,
    distanceFromSiteMeters = distanceFromSiteMeters,
    isWithinGeofence = isWithinGeofence,
    isBackdated = isBackdated,
    approvalStatus = approvalStatus.name,
    approvalNote = approvalNote,
    earnedWage = earnedWage,
    allocatedPaidAmount = allocatedPaidAmount
)

fun RemoteAttendanceDto.toEntity() = AttendanceEntity(
    id = id,
    dailyEntryId = dailyEntryId,
    projectId = projectId,
    workerId = workerId,
    attendanceDate = attendanceDate,
    status = safeEnum(status, AttendanceStatus.PRESENT),
    overtimeHours = overtimeHours,
    latitude = latitude,
    longitude = longitude,
    distanceFromSiteMeters = distanceFromSiteMeters,
    isWithinGeofence = isWithinGeofence,
    isBackdated = isBackdated,
    approvalStatus = safeEnum(approvalStatus, ApprovalStatus.APPROVED),
    approvalNote = approvalNote,
    earnedWage = earnedWage,
    allocatedPaidAmount = allocatedPaidAmount
)

fun PaymentEntity.toRemoteDto(orgId: String) = RemotePaymentDto(
    organizationId = orgId,
    id = id,
    workerId = workerId,
    amount = amount,
    paymentDate = paymentDate,
    note = note,
    method = method,
    createdAt = createdAt
)

fun RemotePaymentDto.toEntity() = PaymentEntity(
    id = id,
    workerId = workerId,
    amount = amount,
    paymentDate = paymentDate,
    note = note,
    method = method,
    createdAt = createdAt
)

fun PaymentAllocationEntity.toRemoteDto(orgId: String) = RemotePaymentAllocationDto(
    organizationId = orgId,
    id = id,
    paymentId = paymentId,
    projectId = projectId,
    workerId = workerId,
    allocatedAmount = allocatedAmount,
    allocationDate = allocationDate,
    note = note
)

fun RemotePaymentAllocationDto.toEntity() = PaymentAllocationEntity(
    id = id,
    paymentId = paymentId,
    projectId = projectId,
    workerId = workerId,
    allocatedAmount = allocatedAmount,
    allocationDate = allocationDate,
    note = note
)

fun MaterialEntity.toRemoteDto(orgId: String) = RemoteMaterialDto(
    organizationId = orgId,
    id = id,
    projectId = projectId,
    itemName = itemName,
    unit = unit,
    quantity = quantity,
    unitPrice = unitPrice,
    totalAmount = totalAmount,
    deliveryDate = deliveryDate,
    addedByRole = addedByRole.name,
    invoiceOrSlipNumber = invoiceOrSlipNumber,
    note = note,
    voucherPhotoUrl = voucherPhotoUrl
)

fun RemoteMaterialDto.toEntity() = MaterialEntity(
    id = id,
    projectId = projectId,
    itemName = itemName,
    unit = unit,
    quantity = quantity,
    unitPrice = unitPrice,
    totalAmount = totalAmount,
    deliveryDate = deliveryDate,
    addedByRole = safeEnum(addedByRole, AddedByRole.CONTRACTOR),
    invoiceOrSlipNumber = invoiceOrSlipNumber,
    note = note,
    voucherPhotoUrl = voucherPhotoUrl
)

fun SiteExpenseEntity.toRemoteDto(orgId: String) = RemoteSiteExpenseDto(
    organizationId = orgId,
    id = id,
    projectId = projectId,
    supervisorId = supervisorId,
    expenseCategory = expenseCategory,
    amount = amount,
    date = date,
    status = status.name,
    rejectionReason = rejectionReason,
    note = note,
    voucherPhotoUrl = voucherPhotoUrl
)

fun RemoteSiteExpenseDto.toEntity() = SiteExpenseEntity(
    id = id,
    projectId = projectId,
    supervisorId = supervisorId,
    expenseCategory = expenseCategory,
    amount = amount,
    date = date,
    status = safeEnum(status, ApprovalStatus.PENDING),
    rejectionReason = rejectionReason,
    note = note,
    voucherPhotoUrl = voucherPhotoUrl
)

fun ClientPaymentEntity.toRemoteDto(orgId: String) = RemoteClientPaymentDto(
    organizationId = orgId,
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paymentDate = paymentDate,
    paymentMethod = paymentMethod,
    receiptNumber = receiptNumber,
    note = note
)

fun RemoteClientPaymentDto.toEntity() = ClientPaymentEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    amount = amount,
    paymentDate = paymentDate,
    paymentMethod = paymentMethod,
    receiptNumber = receiptNumber,
    note = note
)

fun AuditLogEntity.toRemoteDto(orgId: String) = RemoteAuditLogDto(
    organizationId = orgId,
    id = id,
    timestamp = timestamp,
    actorName = actorName,
    actorRole = actorRole,
    actionType = actionType,
    targetRecord = targetRecord,
    oldValues = oldValues,
    newValues = newValues
)

fun RemoteAuditLogDto.toEntity() = AuditLogEntity(
    id = id,
    timestamp = timestamp,
    actorName = actorName,
    actorRole = actorRole,
    actionType = actionType,
    targetRecord = targetRecord,
    oldValues = oldValues,
    newValues = newValues
)

fun BillLedgerEntity.toRemoteDto(orgId: String) = RemoteBillLedgerDto(
    organizationId = orgId,
    id = id,
    projectId = projectId,
    clientId = clientId,
    periodTitle = periodTitle,
    startDate = startDate,
    endDate = endDate,
    totalWages = totalWages,
    totalMaterials = totalMaterials,
    totalSiteExpenses = totalSiteExpenses,
    totalClientPaid = totalClientPaid,
    balanceDue = balanceDue,
    sentAt = sentAt,
    isLocked = isLocked
)

fun RemoteBillLedgerDto.toEntity() = BillLedgerEntity(
    id = id,
    projectId = projectId,
    clientId = clientId,
    periodTitle = periodTitle,
    startDate = startDate,
    endDate = endDate,
    totalWages = totalWages,
    totalMaterials = totalMaterials,
    totalSiteExpenses = totalSiteExpenses,
    totalClientPaid = totalClientPaid,
    balanceDue = balanceDue,
    sentAt = sentAt,
    isLocked = isLocked
)

fun AuthAccountEntity.toRemoteDto(orgId: String) = RemoteAuthAccountDto(
    organizationId = orgId,
    id = id,
    mobile = mobile,
    fullName = fullName,
    organizationName = organizationName,
    email = email,
    role = role.name,
    linkedEntityId = linkedEntityId,
    passwordSalt = passwordSalt,
    passwordHash = passwordHash,
    mustChangePassword = mustChangePassword,
    isActive = isActive,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)

fun RemoteAuthAccountDto.toEntity() = AuthAccountEntity(
    id = id,
    mobile = mobile,
    fullName = fullName,
    organizationName = organizationName,
    email = email,
    role = safeEnum(role, AppRole.WORKER),
    linkedEntityId = linkedEntityId,
    passwordSalt = passwordSalt,
    passwordHash = passwordHash,
    mustChangePassword = mustChangePassword,
    isActive = isActive,
    uniqueCode = uniqueCode,
    createdAt = createdAt
)
