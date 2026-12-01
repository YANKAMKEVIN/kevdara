package dev.kevin.kevdara.di

import dev.kevin.kevdara.data.repository.ProgressRepositoryImpl
import dev.kevin.kevdara.data.time.SystemCalendar
import dev.kevin.kevdara.domain.repository.Calendar
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdara.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdara.domain.usecase.RecordWinUseCase
import dev.kevin.kevdara.domain.usecase.ResetProgressUseCase
import dev.kevin.kevdara.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveRunUseCase
import dev.kevin.kevdara.domain.usecase.TodayUseCase
import dev.kevin.kevdara.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevdara.game.GameDeps
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.presentation.AppConfig
import dev.kevin.kevdara.presentation.AppController
import dev.kevin.kevdara.presentation.GameClock
import dev.kevin.kevdara.presentation.album.AlbumViewModel
import dev.kevin.kevdara.presentation.feedback.GameFeedback
import dev.kevin.kevdara.presentation.game.GameViewModel
import dev.kevin.kevdara.presentation.home.HomeViewModel
import dev.kevin.kevdara.presentation.navigation.AppNavigator
import dev.kevin.kevdara.presentation.settings.SettingsViewModel
import dev.kevin.kevdara.scene.Timing
import dev.kevin.kit.ui.PlatformServices
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
        single<Calendar> { SystemCalendar() }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { SaveRunUseCase(get()) }
        factory { SaveDailyRunUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { RecordDailyWinUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
        factory { TodayUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { GameClock() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory {
            val clock = get<GameClock>()
            GameDeps(
                observeProgress = get(),
                saveRun = get(),
                saveDailyRun = get(),
                recordWin = get(),
                recordDailyWin = get(),
                feedback = get<GameFeedback>(),
                timing = if (get<AppConfig>().fast) Timing.INSTANT else Timing(),
                clock = clock::now,
                solver = Dispatchers.Default,
            )
        }
        viewModel { HomeViewModel(get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { AlbumViewModel(get(), get()) }
        viewModel { (mode: GameMode) -> GameViewModel(mode, get(), get(), get(), get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
