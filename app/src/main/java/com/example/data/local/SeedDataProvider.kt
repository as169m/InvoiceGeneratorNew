package com.example.data.local

import com.example.domain.engine.AdditionalChargeInput
import com.example.domain.engine.InvoiceCalculationEngine
import com.example.domain.engine.InvoiceCalculationRequest
import com.example.domain.engine.LineItemInput
import com.example.domain.model.DiscountType
import com.example.domain.model.InvoiceLifecycleStatus
import com.example.domain.model.InvoiceType
import java.math.BigDecimal

/**
 * Seeds two rich, realistic Indian multi-tenant companies with customers, catalog items,
 * invoices across all lifecycle/payment states, payments, quotations, credit note,
 * recurring schedule, and audit entries so the application is immediately rich and testable.
 */
object SeedDataProvider {

    private const val DAY_MS = 86_400_000L

    suspend fun seedIfEmpty(dao: InvoiceStudioDao) {
        if (dao.countCompanies() > 0) return

        val now = System.currentTimeMillis()

        // ============================================================
        // COMPANY 1: Aether Design Studio Pvt. Ltd. (Karnataka - 29)
        // ============================================================
        val company1Id = dao.insertCompany(
            CompanyEntity(
                name = "Aether Design Studio",
                legalName = "Aether Design Studio Private Limited",
                businessType = "Private Limited",
                gstin = "29AABCA4821F1Z5",
                pan = "AABCA4821F",
                cin = "U74100KA2021PTC148920",
                udyamNumber = "UDYAM-KR-03-0184921",
                email = "billing@aetherstudio.in",
                phone = "+91 80 4128 9400",
                website = "https://aetherstudio.in",
                addressLine1 = "402, 100 Feet Road, Indiranagar",
                addressLine2 = "HAL 2nd Stage",
                city = "Bengaluru",
                state = "Karnataka",
                stateCode = "29",
                postalCode = "560038",
                invoicePrefix = "ADS",
                nextInvoiceSeq = 7,
                quotationPrefix = "QTN",
                nextQuotationSeq = 3,
                creditNotePrefix = "CN",
                nextCreditNoteSeq = 2,
                receiptPrefix = "RCPT",
                nextReceiptSeq = 5,
                defaultTemplateId = "gst_professional",
                primaryBrandColorHex = 0xFF2563EB,
                secondaryBrandColorHex = 0xFF7C3AED,
                signatureLabel = "Ananya Krishnan — Director"
            )
        )

        val bank1Id = dao.insertBankAccount(
            BankAccountEntity(
                companyId = company1Id,
                accountHolderName = "Aether Design Studio Pvt. Ltd.",
                bankName = "HDFC Bank",
                branch = "Indiranagar, Bengaluru",
                accountNumber = "50200074892134",
                ifscCode = "HDFC0000184",
                swiftCode = "HDFCINBB",
                upiId = "aetherstudio@hdfcbank",
                isPrimary = true
            )
        )
        dao.insertBankAccount(
            BankAccountEntity(
                companyId = company1Id,
                accountHolderName = "Aether Design Studio Pvt. Ltd.",
                bankName = "ICICI Bank",
                branch = "Koramangala, Bengaluru",
                accountNumber = "004705019283",
                ifscCode = "ICIC0000047",
                upiId = "aetherdesign@icici",
                isPrimary = false
            )
        )

        // Customers for Company 1
        val cust1 = dao.insertCustomer(
            CustomerEntity(
                companyId = company1Id,
                name = "Veridian Tech Labs Pvt. Ltd.",
                businessName = "Veridian Tech Labs Pvt. Ltd.",
                contactPerson = "Rohan Deshmukh",
                email = "finance@veridiantech.in",
                phone = "+91 98450 22190",
                gstin = "29AADCV9032B1Z8",
                pan = "AADCV9032B",
                billingAddress = "Level 6, Prestige Tech Park, Outer Ring Road",
                shippingAddress = "Level 6, Prestige Tech Park, Outer Ring Road",
                city = "Bengaluru",
                state = "Karnataka",
                stateCode = "29",
                postalCode = "560103",
                creditLimit = 500000.0,
                defaultPaymentTermsDays = 15
            )
        )
        val cust2 = dao.insertCustomer(
            CustomerEntity(
                companyId = company1Id,
                name = "Kalyani Hospitality Group",
                businessName = "Kalyani Hospitality LLP",
                contactPerson = "Meera Nair",
                email = "accounts@kalyanihotels.com",
                phone = "+91 98201 77412",
                gstin = "27AABCK5109M1Z4",
                pan = "AABCK5109M",
                billingAddress = "14B, Nariman Point, Marine Drive",
                shippingAddress = "14B, Nariman Point, Marine Drive",
                city = "Mumbai",
                state = "Maharashtra",
                stateCode = "27",
                postalCode = "400021",
                creditLimit = 1000000.0,
                defaultPaymentTermsDays = 30
            )
        )
        val cust3 = dao.insertCustomer(
            CustomerEntity(
                companyId = company1Id,
                name = "Solstice Coffee Roasters",
                businessName = "Solstice Craft Foods",
                contactPerson = "Kabir Menon",
                email = "kabir@solsticecoffee.in",
                phone = "+91 99001 48320",
                gstin = "29AAHCS3298E1Z2",
                billingAddress = "12th Main, HAL 2nd Stage, Indiranagar",
                shippingAddress = "12th Main, HAL 2nd Stage, Indiranagar",
                city = "Bengaluru",
                state = "Karnataka",
                stateCode = "29",
                postalCode = "560038",
                defaultPaymentTermsDays = 7
            )
        )
        val cust4 = dao.insertCustomer(
            CustomerEntity(
                companyId = company1Id,
                name = "Arjun Malhotra",
                customerType = "INDIVIDUAL",
                contactPerson = "Arjun Malhotra",
                email = "arjun.m@gmail.com",
                phone = "+91 98110 65201",
                billingAddress = "D-44, Defence Colony",
                shippingAddress = "D-44, Defence Colony",
                city = "New Delhi",
                state = "Delhi",
                stateCode = "07",
                postalCode = "110024",
                defaultPaymentTermsDays = 15
            )
        )

        // Products & Services for Company 1
        val prod1 = dao.insertProduct(
            ProductEntity(
                companyId = company1Id,
                itemType = "SERVICE",
                name = "Commercial Interior Space Design",
                sku = "SRV-INT-01",
                description = "Full spatial planning, 3D renders, lighting layout & material boards",
                category = "Interior Design",
                hsnSac = "998391",
                unit = "Sq.ft",
                sellingPrice = 220.0,
                gstRatePercent = 18.0
            )
        )
        val prod2 = dao.insertProduct(
            ProductEntity(
                companyId = company1Id,
                itemType = "SERVICE",
                name = "Brand Identity & Design System",
                sku = "SRV-BRD-02",
                description = "Logo suite, color architecture, typography guidelines & brand book",
                category = "Branding",
                hsnSac = "998391",
                unit = "Job",
                sellingPrice = 85000.0,
                gstRatePercent = 18.0
            )
        )
        val prod3 = dao.insertProduct(
            ProductEntity(
                companyId = company1Id,
                itemType = "SERVICE",
                name = "UI/UX Product Design Retainer",
                sku = "SRV-UX-03",
                description = "Monthly dedicated design sprint, prototypes & engineering handoff",
                category = "Digital Product",
                hsnSac = "998314",
                unit = "Month",
                sellingPrice = 120000.0,
                gstRatePercent = 18.0
            )
        )
        val prod4 = dao.insertProduct(
            ProductEntity(
                companyId = company1Id,
                itemType = "PRODUCT",
                name = "Custom Teak Acoustic Wall Panels",
                sku = "PRD-ACW-04",
                description = "Handcrafted fluted solid teak acoustic panels with matte finish",
                category = "Bespoke Fixtures",
                hsnSac = "441899",
                unit = "Sq.ft",
                sellingPrice = 680.0,
                purchasePrice = 410.0,
                gstRatePercent = 18.0
            )
        )
        dao.insertProduct(
            ProductEntity(
                companyId = company1Id,
                itemType = "SERVICE",
                name = "On-Site Architectural Supervision",
                sku = "SRV-SUP-05",
                description = "Site inspection, contractor coordination & quality audit",
                category = "Consulting",
                hsnSac = "998321",
                unit = "Day",
                sellingPrice = 9500.0,
                gstRatePercent = 18.0
            )
        )

        // Seed 6 realistic invoices across months & statuses for Company 1
        // 1. Paid Intra-state GST Invoice (2 months ago)
        val inv1Id = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust1,
            customerName = "Veridian Tech Labs Pvt. Ltd.",
            customerGstin = "29AADCV9032B1Z8",
            customerAddress = "Level 6, Prestige Tech Park, Outer Ring Road, Bengaluru 560103",
            customerState = "Karnataka",
            customerStateCode = "29",
            invoiceNumber = "ADS/26-27/001",
            invoiceDate = now - 68 * DAY_MS,
            dueDate = now - 53 * DAY_MS,
            poNumber = "PO-VTL-884",
            projectName = "Workspace Redesign Phase 1",
            templateId = "gst_professional",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "UI/UX Product Design Retainer", description = "Q3 Product Design Sprint", hsnSac = "998314", quantity = BigDecimal("1"), unit = "Month", unitPrice = BigDecimal("120000"), gstRatePercent = BigDecimal("18")),
                LineItemInput(name = "Brand Identity & Design System", description = "Design token library & documentation", hsnSac = "998391", quantity = BigDecimal("1"), unit = "Job", unitPrice = BigDecimal("85000"), discountValue = BigDecimal("5"), discountType = DiscountType.PERCENTAGE, gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal("236885.00")
        )
        dao.insertPayment(
            PaymentEntity(
                companyId = company1Id,
                customerId = cust1,
                customerNameSnapshot = "Veridian Tech Labs Pvt. Ltd.",
                invoiceId = inv1Id,
                invoiceNumberSnapshot = "ADS/26-27/001",
                receiptNumber = "RCPT/26-27/001",
                paymentDate = now - 55 * DAY_MS,
                amount = 236885.00,
                paymentMethod = "NEFT",
                transactionReference = "HDFCN2610984412",
                notes = "Full invoice settlement"
            )
        )

        // 2. Paid Inter-state IGST Invoice (Last month)
        val inv2Id = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust2,
            customerName = "Kalyani Hospitality Group",
            customerGstin = "27AABCK5109M1Z4",
            customerAddress = "14B, Nariman Point, Marine Drive, Mumbai 400021",
            customerState = "Maharashtra",
            customerStateCode = "27",
            invoiceNumber = "ADS/26-27/002",
            invoiceDate = now - 38 * DAY_MS,
            dueDate = now - 8 * DAY_MS,
            poNumber = "KH-MUM-2041",
            projectName = "Lobby & Lounge Interiors",
            templateId = "executive_dark",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "Commercial Interior Space Design", description = "Lobby & Executive Lounge (850 sq.ft)", hsnSac = "998391", quantity = BigDecimal("850"), unit = "Sq.ft", unitPrice = BigDecimal("220"), gstRatePercent = BigDecimal("18")),
                LineItemInput(name = "Custom Teak Acoustic Wall Panels", description = "Main reception feature wall", hsnSac = "441899", quantity = BigDecimal("140"), unit = "Sq.ft", unitPrice = BigDecimal("680"), gstRatePercent = BigDecimal("18"))
            ),
            charges = listOf(AdditionalChargeInput(label = "Freight & Safe Packaging", amount = BigDecimal("8500"), gstRatePercent = BigDecimal("18"))),
            paidAmount = BigDecimal("343026.00")
        )
        dao.insertPayment(
            PaymentEntity(
                companyId = company1Id,
                customerId = cust2,
                customerNameSnapshot = "Kalyani Hospitality Group",
                invoiceId = inv2Id,
                invoiceNumberSnapshot = "ADS/26-27/002",
                receiptNumber = "RCPT/26-27/002",
                paymentDate = now - 15 * DAY_MS,
                amount = 343026.00,
                paymentMethod = "RTGS",
                transactionReference = "ICICR2611498730",
                notes = "RTGS transfer received"
            )
        )

        // 3. Partially Paid Invoice (Current month)
        val inv3Id = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust3,
            customerName = "Solstice Coffee Roasters",
            customerGstin = "29AAHCS3298E1Z2",
            customerAddress = "12th Main, HAL 2nd Stage, Indiranagar, Bengaluru 560038",
            customerState = "Karnataka",
            customerStateCode = "29",
            invoiceNumber = "ADS/26-27/003",
            invoiceDate = now - 10 * DAY_MS,
            dueDate = now + 5 * DAY_MS,
            projectName = "Flagship Cafe Experience",
            templateId = "modern_blue",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "Brand Identity & Design System", description = "Packaging, menu boards & signage", hsnSac = "998391", quantity = BigDecimal("1"), unit = "Job", unitPrice = BigDecimal("85000"), gstRatePercent = BigDecimal("18")),
                LineItemInput(name = "Custom Teak Acoustic Wall Panels", description = "Bar counter acoustic cladding", hsnSac = "441899", quantity = BigDecimal("80"), unit = "Sq.ft", unitPrice = BigDecimal("680"), gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal("90000.00")
        )
        dao.insertPayment(
            PaymentEntity(
                companyId = company1Id,
                customerId = cust3,
                customerNameSnapshot = "Solstice Coffee Roasters",
                invoiceId = inv3Id,
                invoiceNumberSnapshot = "ADS/26-27/003",
                receiptNumber = "RCPT/26-27/003",
                paymentDate = now - 6 * DAY_MS,
                amount = 90000.00,
                paymentMethod = "UPI",
                transactionReference = "UPI/432910847521",
                notes = "Milestone 1 advance via UPI"
            )
        )

        // 4. Overdue Invoice (Inter-state Delhi UT - 22 days past due)
        val inv4Id = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust4,
            customerName = "Arjun Malhotra",
            customerGstin = "",
            customerAddress = "D-44, Defence Colony, New Delhi 110024",
            customerState = "Delhi",
            customerStateCode = "07",
            invoiceNumber = "ADS/26-27/004",
            invoiceDate = now - 37 * DAY_MS,
            dueDate = now - 22 * DAY_MS,
            projectName = "Penthouse Study Interiors",
            templateId = "elegant_premium",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "Commercial Interior Space Design", description = "Private study & library suite", hsnSac = "998391", quantity = BigDecimal("420"), unit = "Sq.ft", unitPrice = BigDecimal("220"), gstRatePercent = BigDecimal("18")),
                LineItemInput(name = "On-Site Architectural Supervision", description = "3-day Delhi site review", hsnSac = "998321", quantity = BigDecimal("3"), unit = "Day", unitPrice = BigDecimal("9500"), gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal.ZERO
        )

        // 5. Unpaid Recent Invoice (Current Month, due in 12 days)
        val inv5Id = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust1,
            customerName = "Veridian Tech Labs Pvt. Ltd.",
            customerGstin = "29AADCV9032B1Z8",
            customerAddress = "Level 6, Prestige Tech Park, Outer Ring Road, Bengaluru 560103",
            customerState = "Karnataka",
            customerStateCode = "29",
            invoiceNumber = "ADS/26-27/005",
            invoiceDate = now - 3 * DAY_MS,
            dueDate = now + 12 * DAY_MS,
            poNumber = "PO-VTL-919",
            projectName = "December Design Retainer",
            templateId = "modern_minimal",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "UI/UX Product Design Retainer", description = "December sprint & mobile redesign", hsnSac = "998314", quantity = BigDecimal("1"), unit = "Month", unitPrice = BigDecimal("120000"), gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal.ZERO
        )

        // 6. Draft Invoice
        createCalculatedSeedInvoice(
            dao = dao,
            companyId = company1Id,
            supplierStateCode = "29",
            customerId = cust2,
            customerName = "Kalyani Hospitality Group",
            customerGstin = "27AABCK5109M1Z4",
            customerAddress = "14B, Nariman Point, Marine Drive, Mumbai 400021",
            customerState = "Maharashtra",
            customerStateCode = "27",
            invoiceNumber = "ADS/26-27/006",
            invoiceDate = now,
            dueDate = now + 30 * DAY_MS,
            projectName = "Rooftop Skybar Concept",
            templateId = "creative_studio",
            bankAccountId = bank1Id,
            lifecycleStatus = InvoiceLifecycleStatus.DRAFT,
            items = listOf(
                LineItemInput(name = "Commercial Interior Space Design", description = "Rooftop dining deck concept", hsnSac = "998391", quantity = BigDecimal("600"), unit = "Sq.ft", unitPrice = BigDecimal("220"), gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal.ZERO
        )

        // Credit Note on Inv3 (minor material adjustment)
        dao.insertAdjustmentNote(
            AdjustmentNoteEntity(
                companyId = company1Id,
                customerId = cust3,
                customerNameSnapshot = "Solstice Coffee Roasters",
                invoiceId = inv3Id,
                invoiceNumberSnapshot = "ADS/26-27/003",
                noteType = "CREDIT_NOTE",
                noteNumber = "CN/26-27/001",
                noteDate = now - 4 * DAY_MS,
                taxableAmount = 5000.0,
                taxAmount = 900.0,
                totalAmount = 5900.0,
                reason = "Revised acoustic panel wall area (-7 sq.ft adjustment)"
            )
        )
        // Update inv3 credited amount & balance cleanly
        dao.getInvoiceById(inv3Id)?.let { inv3 ->
            val newBal = (inv3.grandTotal - inv3.amountPaid - 5900.0).coerceAtLeast(0.0)
            dao.updateInvoice(inv3.copy(amountCredited = 5900.0, outstandingBalance = newBal))
        }

        // Seed Quotations
        val qtn1Id = dao.insertQuotation(
            QuotationEntity(
                companyId = company1Id,
                customerId = cust2,
                customerNameSnapshot = "Kalyani Hospitality Group",
                quotationNumber = "QTN/26-27/001",
                quotationDate = now - 5 * DAY_MS,
                validUntilDate = now + 25 * DAY_MS,
                status = "ACCEPTED",
                placeOfSupplyState = "Maharashtra",
                placeOfSupplyStateCode = "27",
                subtotal = 285000.0,
                totalTax = 51300.0,
                grandTotal = 336300.0,
                notes = "Includes 3D walkthrough, lighting BOQ & contractor tender drawings."
            )
        )
        dao.insertQuotationItems(
            listOf(
                QuotationItemEntity(
                    quotationId = qtn1Id,
                    name = "Commercial Interior Space Design",
                    description = "Banquet Hall Renovation (1,000 sq.ft)",
                    hsnSac = "998391",
                    quantity = 1000.0,
                    unit = "Sq.ft",
                    unitPrice = 220.0,
                    gstRatePercent = 18.0,
                    lineTotal = 259600.0
                ),
                QuotationItemEntity(
                    quotationId = qtn1Id,
                    name = "On-Site Architectural Supervision",
                    description = "Dedicated site review visits",
                    hsnSac = "998321",
                    quantity = 7.0,
                    unit = "Day",
                    unitPrice = 9285.71,
                    gstRatePercent = 18.0,
                    lineTotal = 76700.0
                )
            )
        )

        val qtn2Id = dao.insertQuotation(
            QuotationEntity(
                companyId = company1Id,
                customerId = cust3,
                customerNameSnapshot = "Solstice Coffee Roasters",
                quotationNumber = "QTN/26-27/002",
                quotationDate = now - 2 * DAY_MS,
                validUntilDate = now + 13 * DAY_MS,
                status = "SENT",
                placeOfSupplyState = "Karnataka",
                placeOfSupplyStateCode = "29",
                subtotal = 120000.0,
                totalTax = 21600.0,
                grandTotal = 141600.0,
                notes = "Mobile ordering app UI/UX design package."
            )
        )
        dao.insertQuotationItems(
            listOf(
                QuotationItemEntity(
                    quotationId = qtn2Id,
                    name = "UI/UX Product Design Retainer",
                    description = "Cafe loyalty mobile app design",
                    hsnSac = "998314",
                    quantity = 1.0,
                    unit = "Month",
                    unitPrice = 120000.0,
                    gstRatePercent = 18.0,
                    lineTotal = 141600.0
                )
            )
        )

        // Seed Recurring Invoice Schedule
        dao.insertRecurringInvoice(
            RecurringInvoiceEntity(
                companyId = company1Id,
                customerId = cust1,
                customerNameSnapshot = "Veridian Tech Labs Pvt. Ltd.",
                title = "Monthly UI/UX Product Design Retainer",
                frequency = "MONTHLY",
                itemSummary = "UI/UX Product Design Retainer (SAC 998314)",
                baseAmount = 120000.0,
                gstRatePercent = 18.0,
                nextRunDate = now + 25 * DAY_MS,
                lastRunDate = now - 3 * DAY_MS,
                autoIssue = true,
                isActive = true
            )
        )

        // Audit Logs
        dao.insertAuditLog(AuditLogEntity(companyId = company1Id, action = "INVOICE_ISSUED", entityType = "INVOICE", entityRef = "ADS/26-27/005", summary = "Issued GST Tax Invoice to Veridian Tech Labs Pvt. Ltd.", timestamp = now - 3 * DAY_MS))
        dao.insertAuditLog(AuditLogEntity(companyId = company1Id, action = "CREDIT_NOTE_ISSUED", entityType = "CREDIT_NOTE", entityRef = "CN/26-27/001", summary = "Issued Credit Note ₹5,900.00 against ADS/26-27/003", timestamp = now - 4 * DAY_MS))
        dao.insertAuditLog(AuditLogEntity(companyId = company1Id, action = "PAYMENT_RECORDED", entityType = "PAYMENT", entityRef = "RCPT/26-27/003", summary = "Recorded ₹90,000.00 UPI payment from Solstice Coffee Roasters", timestamp = now - 6 * DAY_MS))
        dao.insertAuditLog(AuditLogEntity(companyId = company1Id, action = "PAYMENT_RECORDED", entityType = "PAYMENT", entityRef = "RCPT/26-27/002", summary = "Recorded ₹3,43,026.00 RTGS payment from Kalyani Hospitality Group", timestamp = now - 15 * DAY_MS))

        // ============================================================
        // COMPANY 2: Apex Industrial Supplies (Maharashtra - 27)
        // ============================================================
        val company2Id = dao.insertCompany(
            CompanyEntity(
                name = "Apex Industrial Supplies",
                legalName = "Apex Industrial Hardware & Automation LLP",
                businessType = "LLP",
                gstin = "27AADCA9104K1Z2",
                pan = "AADCA9104K",
                email = "sales@apexindustrial.in",
                phone = "+91 20 2749 3300",
                website = "https://apexindustrial.in",
                addressLine1 = "Plot C-18, MIDC Bhosari Industrial Area",
                city = "Pune",
                state = "Maharashtra",
                stateCode = "27",
                postalCode = "411026",
                invoicePrefix = "APX",
                nextInvoiceSeq = 3,
                quotationPrefix = "AQ",
                nextQuotationSeq = 2,
                creditNotePrefix = "ACN",
                nextCreditNoteSeq = 1,
                receiptPrefix = "AR",
                nextReceiptSeq = 2,
                defaultTemplateId = "industrial",
                primaryBrandColorHex = 0xFF059669,
                secondaryBrandColorHex = 0xFF0D9488,
                signatureLabel = "Vikram Kulkarni — Managing Partner"
            )
        )

        val bank2Id = dao.insertBankAccount(
            BankAccountEntity(
                companyId = company2Id,
                accountHolderName = "Apex Industrial Hardware LLP",
                bankName = "Axis Bank",
                branch = "Bhosari MIDC, Pune",
                accountNumber = "921020048591204",
                ifscCode = "UTIB0001042",
                upiId = "apexindustrial@axisbank",
                isPrimary = true
            )
        )

        val c2Cust1 = dao.insertCustomer(
            CustomerEntity(
                companyId = company2Id,
                name = "Bharati Precision Engineering",
                businessName = "Bharati Precision Engineering Pvt. Ltd.",
                contactPerson = "Sanjay Joshi",
                email = "procurement@bharatiprecision.com",
                phone = "+91 98220 54109",
                gstin = "27AABCB6192H1Z1",
                billingAddress = "Sector 7, Chakan Industrial Estate",
                shippingAddress = "Sector 7, Chakan Industrial Estate",
                city = "Pune",
                state = "Maharashtra",
                stateCode = "27",
                postalCode = "410501",
                defaultPaymentTermsDays = 30
            )
        )
        dao.insertProduct(
            ProductEntity(
                companyId = company2Id,
                itemType = "PRODUCT",
                name = "Heavy-Duty Pneumatic Actuator Valve",
                sku = "PNV-440",
                description = "Stainless steel 316 body, 10 bar operating pressure",
                category = "Pneumatics",
                hsnSac = "848180",
                unit = "PCS",
                sellingPrice = 4250.0,
                purchasePrice = 3100.0,
                gstRatePercent = 18.0
            )
        )
        dao.insertProduct(
            ProductEntity(
                companyId = company2Id,
                itemType = "PRODUCT",
                name = "Industrial Hydraulic Hose Assembly (5m)",
                sku = "HYD-5M",
                description = "High-pressure double wire braided hose with BSP fittings",
                category = "Hydraulics",
                hsnSac = "400922",
                unit = "Set",
                sellingPrice = 2890.0,
                purchasePrice = 1950.0,
                gstRatePercent = 18.0
            )
        )

        val c2Inv1 = createCalculatedSeedInvoice(
            dao = dao,
            companyId = company2Id,
            supplierStateCode = "27",
            customerId = c2Cust1,
            customerName = "Bharati Precision Engineering",
            customerGstin = "27AABCB6192H1Z1",
            customerAddress = "Sector 7, Chakan Industrial Estate, Pune 410501",
            customerState = "Maharashtra",
            customerStateCode = "27",
            invoiceNumber = "APX/26-27/001",
            invoiceDate = now - 14 * DAY_MS,
            dueDate = now + 16 * DAY_MS,
            poNumber = "BPE/2026/771",
            projectName = "Assembly Line Expansion",
            templateId = "industrial",
            bankAccountId = bank2Id,
            lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
            items = listOf(
                LineItemInput(name = "Heavy-Duty Pneumatic Actuator Valve", hsnSac = "848180", quantity = BigDecimal("24"), unit = "PCS", unitPrice = BigDecimal("4250"), gstRatePercent = BigDecimal("18")),
                LineItemInput(name = "Industrial Hydraulic Hose Assembly (5m)", hsnSac = "400922", quantity = BigDecimal("15"), unit = "Set", unitPrice = BigDecimal("2890"), gstRatePercent = BigDecimal("18"))
            ),
            paidAmount = BigDecimal("100000.00")
        )
        dao.insertPayment(
            PaymentEntity(
                companyId = company2Id,
                customerId = c2Cust1,
                customerNameSnapshot = "Bharati Precision Engineering",
                invoiceId = c2Inv1,
                invoiceNumberSnapshot = "APX/26-27/001",
                receiptNumber = "AR/26-27/001",
                paymentDate = now - 5 * DAY_MS,
                amount = 100000.0,
                paymentMethod = "NEFT",
                transactionReference = "AXISN2611904411",
                notes = "Part payment received"
            )
        )
        dao.insertAuditLog(AuditLogEntity(companyId = company2Id, action = "INVOICE_ISSUED", entityType = "INVOICE", entityRef = "APX/26-27/001", summary = "Issued wholesale GST invoice to Bharati Precision Engineering", timestamp = now - 14 * DAY_MS))
    }

    private suspend fun createCalculatedSeedInvoice(
        dao: InvoiceStudioDao,
        companyId: Long,
        supplierStateCode: String,
        customerId: Long,
        customerName: String,
        customerGstin: String,
        customerAddress: String,
        customerState: String,
        customerStateCode: String,
        invoiceNumber: String,
        invoiceDate: Long,
        dueDate: Long,
        poNumber: String = "",
        projectName: String = "",
        templateId: String,
        bankAccountId: Long?,
        lifecycleStatus: InvoiceLifecycleStatus,
        items: List<LineItemInput>,
        charges: List<AdditionalChargeInput> = emptyList(),
        paidAmount: BigDecimal = BigDecimal.ZERO
    ): Long {
        val calc = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = supplierStateCode,
                placeOfSupplyStateCode = customerStateCode,
                items = items,
                additionalCharges = charges,
                autoRoundOff = true,
                totalPaid = paidAmount
            )
        )
        val payStatus = InvoiceCalculationEngine.derivePaymentStatus(
            lifecycleStatus = lifecycleStatus,
            grandTotal = calc.grandTotal,
            totalPaid = paidAmount,
            totalCredited = BigDecimal.ZERO,
            dueDateEpochMillis = dueDate
        )
        val invoiceId = dao.insertInvoice(
            InvoiceEntity(
                companyId = companyId,
                customerId = customerId,
                customerNameSnapshot = customerName,
                customerGstinSnapshot = customerGstin,
                customerAddressSnapshot = customerAddress,
                customerStateSnapshot = customerState,
                customerStateCodeSnapshot = customerStateCode,
                invoiceNumber = invoiceNumber,
                invoiceType = InvoiceType.GST_TAX_INVOICE.name,
                lifecycleStatus = lifecycleStatus.name,
                paymentStatus = payStatus.name,
                invoiceDate = invoiceDate,
                dueDate = dueDate,
                poNumber = poNumber,
                projectName = projectName,
                placeOfSupplyState = customerState,
                placeOfSupplyStateCode = customerStateCode,
                subtotal = calc.grossSubtotal.toDouble(),
                totalDiscount = (calc.totalItemDiscount + calc.totalInvoiceDiscount).toDouble(),
                totalTaxableValue = calc.totalTaxableValue.toDouble(),
                totalAdditionalCharges = calc.totalAdditionalCharges.toDouble(),
                totalCgst = calc.totalCgst.toDouble(),
                totalSgst = calc.totalSgst.toDouble(),
                totalIgst = calc.totalIgst.toDouble(),
                totalCess = calc.totalCess.toDouble(),
                totalTax = calc.totalTax.toDouble(),
                roundOffAdjustment = calc.roundOffAdjustment.toDouble(),
                grandTotal = calc.grandTotal.toDouble(),
                amountPaid = paidAmount.toDouble(),
                outstandingBalance = calc.outstandingBalance.toDouble(),
                templateId = templateId,
                bankAccountId = bankAccountId,
                notes = "Thank you for partnering with us. Please quote the invoice number during bank transfer.",
                termsAndConditions = "1. Payment due within agreed credit period.\n2. Subject to local jurisdiction."
            )
        )
        dao.insertInvoiceItems(
            calc.lines.mapIndexed { idx, line ->
                InvoiceItemEntity(
                    invoiceId = invoiceId,
                    sortOrder = idx,
                    name = line.input.name,
                    description = line.input.description,
                    hsnSac = line.input.hsnSac,
                    quantity = line.input.quantity.toDouble(),
                    unit = line.input.unit,
                    unitPrice = line.input.unitPrice.toDouble(),
                    discountValue = line.input.discountValue.toDouble(),
                    discountType = line.input.discountType.name,
                    gstRatePercent = line.input.gstRatePercent.toDouble(),
                    cessRatePercent = line.input.cessRatePercent.toDouble(),
                    taxInclusive = line.input.taxInclusive,
                    taxableValue = line.taxableValue.toDouble(),
                    cgstAmount = line.cgstAmount.toDouble(),
                    sgstAmount = line.sgstAmount.toDouble(),
                    igstAmount = line.igstAmount.toDouble(),
                    cessAmount = line.cessAmount.toDouble(),
                    lineTotal = line.lineTotal.toDouble()
                )
            }
        )
        if (calc.charges.isNotEmpty()) {
            dao.insertInvoiceCharges(
                calc.charges.map { ch ->
                    InvoiceChargeEntity(
                        invoiceId = invoiceId,
                        label = ch.input.label,
                        amount = ch.taxableAmount.toDouble(),
                        gstRatePercent = ch.input.gstRatePercent.toDouble(),
                        taxAmount = ch.totalTaxAmount.toDouble(),
                        totalAmount = ch.totalAmount.toDouble()
                    )
                }
            )
        }
        return invoiceId
    }
}
