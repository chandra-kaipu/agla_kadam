package com.aglakadam.app.core.model

enum class MainCategory {
    BANK,
    CAR,
    POLICE_STATION
}

enum class ServiceDestination(val category: MainCategory) {
    BANK_DEPOSIT(MainCategory.BANK),
    BANK_BORROW(MainCategory.BANK),
    BANK_TRANSFER(MainCategory.BANK),
    BANK_CAMERA(MainCategory.BANK),
    CAR_LEARNER_LICENSE(MainCategory.CAR),
    CAR_DL_RENEWAL(MainCategory.CAR),
    CAR_OWNERSHIP_TRANSFER(MainCategory.CAR),
    POLICE_LOST_ITEM(MainCategory.POLICE_STATION),
    POLICE_WRITTEN_COMPLAINT(MainCategory.POLICE_STATION)
}
