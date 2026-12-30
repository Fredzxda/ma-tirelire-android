function Get-ValidationPlan {
    param([string]$Suite, [string]$FullReason)
    $prefix = 'org.matirelire.android.'
    $units = @(); $devices = @()
    switch ($Suite) {
        'None' { }
        'SettingsPages' { $units = @('SettingsNavigationTest','ReferenceCatalogTest','ChequebooksTest','ValueDatesTest','AlertsTest','SnapshotCodecTest','BackupCheckpointTest'); $devices = @(
            'SettingsNavigationDeviceTest','SettingsReferencesDeviceTest','SettingsUsageDeviceTest','SettingsVaultDeviceTest',
            'OperationsUiDeviceTest#landscapeCategoryPanesKeepHeightAndScrollToLastItems',
            'ChequebooksDeviceTest',
            'ExportDeviceTest#decryptingRequiresPlainWarningAndClearingDropsPendingSession') }
        'Imports' { $units = @('CsvImportTest','SnapshotCodecTest','BackupCheckpointTest','AccountLifecycleTest','DemoViewModelTest','TransferWorkflowTest','StatisticsTest'); $devices = @(
            'CsvImportDeviceTest','EntryLayoutDeviceTest',
            'StatisticsDeviceTest#nestedBarsShareOriginAndExportStaysInHeaderAfterScroll',
            'VisualRefreshDeviceTest#portraitFullEntryKeepsActionsAboveKeyboard',
            'VisualRefreshDeviceTest#landscapeLargeTextFullEntryKeepsActionsAboveKeyboard',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry') }
        'ReminderClearing' { $units = @('AlertsTest','ReminderLinksTest'); $devices = @('AlertsDeviceTest#notificationListIsScopedAndShowsHandledDeletedAndMissingStates','AlertsDeviceTest#manualEntryCanUnclearWithoutExposingThatActionInReminders') }
        'Alerts' { $units = @('AlertsTest','AlertsIntegrationTest','ReminderLinksTest','SnapshotCodecTest'); $devices = @('AlertsDeviceTest') }
        'TemplateInput' { $units = @('EntryTemplatesTest'); $devices = @('EntryTemplatesDeviceTest#saveFindApplyAndLandscapeControlsRemainReachable') }
        'Templates' { $units = @('EntryTemplatesTest','SnapshotCodecTest','ReferenceCatalogTest','AccountLifecycleTest','ChequebooksTest'); $devices = @('EntryTemplatesDeviceTest') }
        'ValueDates' { $units = @('ValueDatesTest','SessionGraceTest','AuthenticationAttemptsTest','AutomaticUnlockTest','SnapshotCodecTest','ReferenceCatalogTest','BankDetailsTest'); $devices = @('ValueDatesDeviceTest','SessionMaskDeviceTest') }
        'ChequePayment' { $units = @('ChequebooksTest'); $devices = @('ChequebooksDeviceTest#chequeNumberProposedCancelledAndConsumedOnlyWhenSaving') }
        'Chequebooks' { $units = @('ChequebooksTest','AuthenticationAttemptsTest','SnapshotCodecTest','BankDetailsTest'); $devices = @('ChequebooksDeviceTest') }
        'Parties' { $units = @('PartiesTest','InternalPartyCleanupTest','MerchantTest','TransactionSearchTest','NavigationResumeTest'); $devices = @('PartiesDeviceTest') }
        'Merchant' { $units = @('MerchantTest','SnapshotCodecTest','DescriptionSuggestionsTest'); $devices = @('MerchantDeviceTest') }
        'Usability' { $units = @('TransactionSearchTest','BankDetailsTest','NavigationResumeTest'); $devices = @('UsabilityDeviceTest') }
        'BankFields' { $units = @('BankDetailsTest','SnapshotCodecTest','TransferWorkflowTest','SeriesRevisionTest'); $devices = @('BankFieldsDeviceTest') }
        'NextDate' { $units = @('SeriesNextDateTest','SeriesRevisionTest','RecurrencesTest'); $devices = @('SeriesNextDateDeviceTest') }
        'Icons' { $units = @('CategoryIconsTest','CategoryHierarchyTest','ReferenceCatalogTest'); $devices = @('CategoryIconsDeviceTest') }
        'Forms' { $units = @('DemoViewModelTest','TransferWorkflowTest','CurrenciesTest'); $devices = @('EntryLayoutDeviceTest') }
        'Visual087' { $units = @('StatisticsTest','StatisticsPreferencesTest','EntryPaymentDefaultsTest','DemoViewModelTest','TransferWorkflowTest','CurrenciesTest','DescriptionSuggestionsTest','MerchantTest','EntryTemplatesTest','PartiesTest','ReferenceCatalogTest'); $devices = @(
            'CompactCardsDeviceTest','StatisticsDeviceTest','EntryLayoutDeviceTest',
            'EntryTemplatesDeviceTest#saveFindApplyAndLandscapeControlsRemainReachable',
            'VisualRefreshDeviceTest#portraitFullEntryKeepsActionsAboveKeyboard',
            'VisualRefreshDeviceTest#landscapeLargeTextFullEntryKeepsActionsAboveKeyboard',
            'ExportDeviceTest#operationsExportUsesFilteredRowsAndPreservesPointingTarget',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry') }
        'Exports' { $units = @('LedgerCsvExportTest','ExportArchiveTest','StatisticsTest','TransactionOrderTest','TransactionSearchTest','AccountPeriodTest'); $devices = @(
            'ExportDeviceTest',
            'OperationsUiDeviceTest#inlineSearchCombinesWithPeriodAndClosingPreservesCriteria',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry',
            'OperationsUiDeviceTest#blankOutsideTapDismissesWithoutClearingQuery') }
        'Operations' { $units = @('TransactionOrderTest','TransactionSearchTest','AccountPeriodTest'); $devices = @(
            'OperationsUiDeviceTest#inlineSearchCombinesWithPeriodAndClosingPreservesCriteria',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry',
            'OperationsUiDeviceTest#blankOutsideTapDismissesWithoutClearingQuery') }
        'AdvancedSearch' { $units = @('AdvancedSearchTest','TransactionSearchTest','TransactionOrderTest','AccountPeriodTest','NavigationResumeTest'); $devices = @(
            'AdvancedSearchDeviceTest',
            'OperationsUiDeviceTest#landscapeCategoryPanesKeepHeightAndScrollToLastItems',
            'OperationsUiDeviceTest#inlineSearchCombinesWithPeriodAndClosingPreservesCriteria',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry',
            'OperationsUiDeviceTest#blankOutsideTapDismissesWithoutClearingQuery') }
        'BatchActions' { $units = @('BatchActionsTest','PointingTest','SnapshotCodecTest','RecurrenceConfirmationTest','StatusActionTest','ReconciliationTest','TransferTest','ReminderLinksTest'); $devices = @('Release083DeviceTest') }
        'Reconciliation' { $units = @('ReconciliationSearchTest','ReconciliationTest','PointingTest','BankDetailsTest','SnapshotCodecTest','DescriptionSuggestionsTest','MerchantTest'); $devices = @('Release084DeviceTest') }
        'ForecastBalances' { $units = @('ForecastBalancesTest','AnticipationTest','UpcomingOccurrencesTest','CurrenciesTest'); $devices = @('ForecastBalancesDeviceTest') }
        'Statistics' { $units = @('StatisticsTest','StatisticsPreferencesTest','SnapshotCodecTest','AnticipationTest'); $devices = @('StatisticsDeviceTest') }
        'VisualRefresh' { $units = @('StatisticsTest','StatisticsPreferencesTest','AccountProjectionTest','ForecastBalancesTest','NavigationResumeTest','VisualRefreshTest','SnapshotCodecTest','ReferenceCatalogTest','AnticipationTest'); $devices = @(
            'StatisticsDeviceTest','VisualRefreshDeviceTest',
            'Release084DeviceTest#fixedSuggestionsPortrait','Release084DeviceTest#fixedSuggestionsLandscape',
            'OperationsUiDeviceTest#inlineSearchCombinesWithPeriodAndClosingPreservesCriteria',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry',
            'OperationsUiDeviceTest#blankOutsideTapDismissesWithoutClearingQuery',
            'EntryLayoutDeviceTest#portraitCompanionFieldsKeepMostWidthForAmountAndDescription',
            'EntryLayoutDeviceTest#landscapeCompanionFieldsAndLastActionRemainReachable',
            'EntryLayoutDeviceTest#enlargedTextStacksSelectorsAndStillReachesFinalAction') }
        'VisualFidelity' { $units = @('StatisticsTest','AccountProjectionTest','DescriptionSuggestionsTest','MerchantTest','TransactionOrderTest','TransactionSearchTest','AccountPeriodTest'); $devices = @(
            'StatisticsDeviceTest','VisualFidelityDeviceTest',
            'VisualRefreshDeviceTest#portraitSettingsAccountsAndSystemBarsStayConsistent',
            'VisualRefreshDeviceTest#landscapeLargeTextKeepsSettingsAndLastAccountReachable',
            'VisualRefreshDeviceTest#portraitFullEntryKeepsActionsAboveKeyboard',
            'VisualRefreshDeviceTest#landscapeLargeTextFullEntryKeepsActionsAboveKeyboard',
            'Release084DeviceTest#fixedSuggestionsPortrait','Release084DeviceTest#fixedSuggestionsLandscape',
            'OperationsUiDeviceTest#inlineSearchCombinesWithPeriodAndClosingPreservesCriteria',
            'OperationsUiDeviceTest#firstOutsideClickEditsOnceAndPointingNeverOpensEntry',
            'OperationsUiDeviceTest#blankOutsideTapDismissesWithoutClearingQuery',
            'EntryLayoutDeviceTest#portraitCompanionFieldsKeepMostWidthForAmountAndDescription',
            'EntryLayoutDeviceTest#landscapeCompanionFieldsAndLastActionRemainReachable',
            'EntryLayoutDeviceTest#enlargedTextStacksSelectorsAndStillReachesFinalAction') }
        'Suggestions' { $units = @('DescriptionSuggestionsTest','MerchantTest'); $devices = @('Release084DeviceTest#fixedSuggestionsPortrait','Release084DeviceTest#fixedSuggestionsLandscape') }
        'Storage' { $units = @('SnapshotCodecTest','security.*','BackupCheckpointTest'); $devices = @('VaultStorageDeviceTest') }
        'Full' { if ([string]::IsNullOrWhiteSpace($FullReason)) { throw 'Full exige -FullReason avec une justification concrete.' }; $devices = @('SettingsNavigationDeviceTest','SettingsReferencesDeviceTest','SettingsUsageDeviceTest','SettingsVaultDeviceTest','CsvImportDeviceTest','CompactCardsDeviceTest','ExportDeviceTest','VisualFidelityDeviceTest','VisualRefreshDeviceTest','StatisticsDeviceTest','ForecastBalancesDeviceTest','Release084DeviceTest','Release083DeviceTest','AdvancedSearchDeviceTest','AlertsDeviceTest','EntryTemplatesDeviceTest','VaultStorageDeviceTest','OperationsUiDeviceTest','EntryLayoutDeviceTest','CategoryIconsDeviceTest','SeriesNextDateDeviceTest','BankFieldsDeviceTest','UsabilityDeviceTest','MerchantDeviceTest','PartiesDeviceTest','ChequebooksDeviceTest','ValueDatesDeviceTest','SessionMaskDeviceTest') }
        default { throw 'Choisir explicitement -Suite None, SettingsPages, Imports, ReminderClearing, Alerts, TemplateInput, Templates, ChequePayment, ValueDates, Chequebooks, Parties, Merchant, Usability, BankFields, NextDate, Icons, Forms, Operations, Exports, Visual087, AdvancedSearch, BatchActions, Reconciliation, ForecastBalances, Statistics, VisualRefresh, VisualFidelity, Suggestions, Storage ou Full. Aucun test lance.' }
    }
    [pscustomobject]@{
        Suite = $Suite
        UnitTests = @($units | ForEach-Object { $prefix + $_ })
        DeviceClasses = (@($devices | ForEach-Object { $prefix + $_ }) -join ',')
        AllUnitTests = ($Suite -eq 'Full')
    }
}

function Get-ValidationBuildTasks($Plan, [switch]$IncludeDeviceTestApk) {
    $tasks = @('assembleDebug', 'lintDebug')
    if ($IncludeDeviceTestApk) { $tasks += 'assembleDebugAndroidTest' }
    if ($Plan.AllUnitTests -or $Plan.UnitTests.Count -gt 0) {
        $tasks += 'testDebugUnitTest'
        foreach ($filter in $Plan.UnitTests) { $tasks += @('--tests', $filter) }
    }
    return $tasks
}
