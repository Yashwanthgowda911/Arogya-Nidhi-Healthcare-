package com.arogyanidhi.project61.data

import com.arogyanidhi.project61.R
import com.arogyanidhi.project61.model.EligibilityCriteria
import com.arogyanidhi.project61.model.HealthScheme
import com.arogyanidhi.project61.model.Hospital

object DataProvider {
    val schemes = listOf(
        HealthScheme(
            id = "PMJAY",
            nameResId = R.string.scheme_pmjay_name,
            descriptionResId = R.string.scheme_pmjay_desc,
            requiredDocumentsResIds = listOf(R.string.doc_aadhar, R.string.doc_ration, R.string.doc_bpl, R.string.doc_income),
            eligibilityCriteria = EligibilityCriteria(requiresBpl = true)
        ),
        HealthScheme(
            id = "JSSK",
            nameResId = R.string.scheme_jssk_name,
            descriptionResId = R.string.scheme_jssk_desc,
            requiredDocumentsResIds = listOf(R.string.doc_aadhar, R.string.doc_anc),
            eligibilityCriteria = EligibilityCriteria(minFamilySize = 1)
        ),
        HealthScheme(
            id = "RAN",
            nameResId = R.string.scheme_ran_name,
            descriptionResId = R.string.scheme_ran_desc,
            requiredDocumentsResIds = listOf(R.string.doc_bpl, R.string.doc_medical, R.string.doc_income),
            eligibilityCriteria = EligibilityCriteria(requiresBpl = true, maxAnnualIncome = 100000)
        ),
        HealthScheme(
            id = "DISABILITY_SCHEME",
            nameResId = R.string.scheme_disability_name,
            descriptionResId = R.string.scheme_disability_desc,
            requiredDocumentsResIds = listOf(R.string.doc_disability, R.string.doc_aadhar),
            eligibilityCriteria = EligibilityCriteria(requiresDisability = true)
        ),
        HealthScheme(
            id = "WORKER_SCHEME",
            nameResId = R.string.scheme_worker_name,
            descriptionResId = R.string.scheme_worker_desc,
            requiredDocumentsResIds = listOf(R.string.doc_worker_id, R.string.doc_aadhar, R.string.doc_employer),
            eligibilityCriteria = EligibilityCriteria(occupations = listOf("Farmer", "Construction", "Laborer"))
        )
    )

    val hospitals = listOf(
        Hospital(R.string.hosp_apollo, R.string.dist_central, R.string.addr_apollo, "044-28293333", listOf("PMJAY", "RAN"), 13.0645, 80.2494),
        Hospital(R.string.hosp_fortis, R.string.dist_north, R.string.addr_fortis, "011-45302222", listOf("PMJAY", "JSSK"), 28.7161, 77.1651),
        Hospital(R.string.hosp_max, R.string.dist_east, R.string.addr_max, "011-43033333", listOf("STATE_SCHEME_A"), 28.6310, 77.3060),
        Hospital(R.string.hosp_district, R.string.dist_west, R.string.addr_district, "011-22233344", listOf("PMJAY", "JSSK", "WORKER_SCHEME"), 19.0760, 72.8777),
        Hospital(R.string.hosp_charity, R.string.dist_south, R.string.addr_charity, "011-55566677", listOf("RAN", "DISABILITY_SCHEME"), 12.9716, 77.5946),
        Hospital(R.string.hosp_maternity, R.string.dist_north, R.string.addr_maternity, "011-99887766", listOf("JSSK"), 28.6750, 77.2210)
    )
}
