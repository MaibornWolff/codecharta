import { LocationStrategy } from "@angular/common"
import { provideHttpClient, withInterceptorsFromDi, withXhr } from "@angular/common/http"
import { APP_INITIALIZER, ApplicationConfig, provideAppInitializer } from "@angular/core"
import { provideRouter, RouteReuseStrategy, Routes } from "@angular/router"
import { provideEffects } from "@ngrx/effects"
import { provideStore } from "@ngrx/store"
import { ChangelogFacade } from "app/codeCharta/features/changelog/facade"
import { codeMapEffects } from "app/codeCharta/features/codeMap/effects/codeMap.effects"
import { fileExtensionBarEffects } from "app/codeCharta/features/fileExtensionBar/effects/fileExtensionBar.effects"
import { labelSettingsEffects } from "app/codeCharta/features/labelSettings/effects/labelSettings.effects"
import { localSourceEffects } from "app/codeCharta/features/localSource/effects/localSource.effects"
import { mapExplorerEffects } from "app/codeCharta/features/mapExplorer/effects/mapExplorer.effects"
import { metricsBarEffects } from "app/codeCharta/features/metricsBar/effects/metricsBar.effects"
import { navBarEffects } from "app/codeCharta/features/navBar/effects/navBar.effects"
import { initializePlugins } from "app/codeCharta/features/plugins/facade"
import { sharedEffects } from "app/codeCharta/features/shared/effects/shared.effects"
import { loadEffects } from "app/codeCharta/load/effects/load.effects"
import { CloseDialogsOfLeftViewEffect } from "app/codeCharta/routing/closeDialogsOfLeftView.effect"
import { KeepAliveRouteReuseStrategy } from "app/codeCharta/routing/keepAliveRouteReuse.strategy"
import { QueryPreservingHashLocationStrategy } from "app/codeCharta/routing/queryPreservingHashLocation.strategy"
import { PLUGIN_VIEW_ROUTE_PATH, routePaths } from "app/codeCharta/routing/routePaths"
import { showSpinnerBeforeBuildingView } from "app/codeCharta/routing/showSpinnerBeforeBuildingView.guard"
import { appReducers, setStateMiddleware } from "app/codeCharta/stores/rootStore/store"
import { domainViewEffects } from "app/codeCharta/views/domainView/effects/domainView.effects"
import { MetricsViewComponent } from "app/codeCharta/views/metricsView/metricsView.component"

export const routes: Routes = [
    { path: routePaths.metrics, component: MetricsViewComponent, canActivate: [showSpinnerBeforeBuildingView] },
    // Lazy: the domain and dependency views are all that pull in echarts, which no metric-view user needs.
    {
        path: routePaths.domain,
        canActivate: [showSpinnerBeforeBuildingView],
        loadComponent: () => import("app/codeCharta/views/domainView/domainView.component").then(m => m.DomainViewComponent)
    },
    {
        path: routePaths.dependencies,
        canActivate: [showSpinnerBeforeBuildingView],
        loadComponent: () => import("app/codeCharta/views/dependencyView/dependencyView.component").then(m => m.DependencyViewComponent)
    },
    {
        path: PLUGIN_VIEW_ROUTE_PATH,
        canActivate: [showSpinnerBeforeBuildingView],
        loadComponent: () => import("app/codeCharta/views/pluginView/pluginView.component").then(m => m.PluginViewComponent)
    }
]

export const locationStrategyProvider = { provide: LocationStrategy, useClass: QueryPreservingHashLocationStrategy }

export const routerProviders = [provideRouter(routes), locationStrategyProvider] as const

export const appConfig: ApplicationConfig = {
    providers: [
        provideHttpClient(withXhr(), withInterceptorsFromDi()),

        provideStore(appReducers, { metaReducers: [setStateMiddleware] }),

        ...routerProviders,

        { provide: RouteReuseStrategy, useClass: KeepAliveRouteReuseStrategy },

        provideEffects([
            ...codeMapEffects,
            ...metricsBarEffects,
            ...labelSettingsEffects,
            ...localSourceEffects,
            CloseDialogsOfLeftViewEffect,
            ...fileExtensionBarEffects,
            ...navBarEffects,
            ...sharedEffects,
            ...loadEffects,
            ...domainViewEffects,
            ...mapExplorerEffects
        ]),

        provideAppInitializer(initializePlugins),

        {
            provide: APP_INITIALIZER,
            useFactory: (changelogFacade: ChangelogFacade) => () => changelogFacade.synchronizeVersion(),
            deps: [ChangelogFacade],
            multi: true
        }
    ]
}
