package com.example.concessionaria

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.concessionaria.data.repository.ConcessionariaRepository
import com.example.concessionaria.domain.Dashboard
import com.example.concessionaria.domain.Record
import com.example.concessionaria.domain.SaleItem
import com.example.concessionaria.preferences.AppSettings
import com.example.concessionaria.preferences.UserPreferences
import com.example.concessionaria.ui.theme.ConcessionariaTheme
import com.example.concessionaria.viewmodel.AppViewModel
import com.example.concessionaria.viewmodel.AppUiState
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Permite que o conteúdo Compose ocupe toda a área disponível da tela.
        enableEdgeToEdge()
        // Cria as dependências compartilhadas pela interface e pelo ViewModel.
        val preferences = UserPreferences(applicationContext)
        val repository = ConcessionariaRepository.create(preferences)
        setContent {
            val viewModel: AppViewModel = viewModel(
                factory = AppViewModel.factory(repository, preferences)
            )
            val settings by preferences.settings.collectAsState(initial = AppSettings())
            ConcessionariaTheme(darkTheme = settings.darkTheme, dynamicColor = false) {
                ConcessionariaApp(viewModel, preferences, settings)
            }
        }
    }
}

private data class ResourceSpec(
    // Descreve o título e os campos exibidos em cada módulo de cadastro.
    val title: String,
    val fields: List<FormField>,
    val createOnly: Boolean = false
)

private data class FormField(
    val key: String,
    val label: String,
    val required: Boolean = true
)

private data class Choice(val value: String, val label: String)

private val resourceSpecs = mapOf(
    "usuarios" to ResourceSpec(
        "Funcionários",
        listOf(
            FormField("nome", "Nome"),
            FormField("email", "Email"),
            FormField("cargo", "Cargo (admin ou vendedor)"),
            FormField("senha", "Senha (mínimo 8 caracteres)", required = false)
        )
    ),
    "clientes" to ResourceSpec(
        "Clientes",
        listOf(
            FormField("nome", "Nome"),
            FormField("cpf", "CPF (11 dígitos)"),
            FormField("telefone", "Telefone"),
            FormField("email", "Email", required = false),
            FormField("endereco", "Endereço")
        )
    ),
    "marcas" to ResourceSpec(
        "Marcas",
        listOf(FormField("nome", "Nome"), FormField("pais_origem", "País de origem"))
    ),
    "veiculos" to ResourceSpec(
        "Veículos",
        listOf(
            FormField("marca_id", "Marca"),
            FormField("modelo", "Modelo"),
            FormField("ano", "Ano"),
            FormField("cor", "Cor"),
            FormField("quilometragem", "Quilometragem"),
            FormField("preco", "Preço (R$)"),
            FormField("quantidade_estoque", "Quantidade disponível")
        )
    ),
    "vendas" to ResourceSpec(
        "Vendas",
        listOf(
            FormField("cliente_id", "Cliente"),
            FormField("veiculo_id", "Veículo disponível"),
            FormField("data_venda", "Data da venda (AAAA-MM-DD)"),
            FormField("valor_venda", "Valor da venda (R$)"),
            FormField("forma_pagamento", "Forma de pagamento")
        ),
        createOnly = true
    )
)

private val resourceNames = listOf("veiculos", "clientes", "marcas", "vendas", "usuarios")
private val resourceEmoji = mapOf(
    "veiculos" to "🚗",
    "clientes" to "👥",
    "marcas" to "🏷️",
    "vendas" to "💰",
    "usuarios" to "👤"
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ConcessionariaApp(
    viewModel: AppViewModel,
    preferences: UserPreferences,
    settings: AppSettings
) {
    // Observa o estado compartilhado e controla a navegação conforme a sessão.
    val state by viewModel.state.collectAsState()
    val navController = rememberNavController()
    val navEntry by navController.currentBackStackEntryAsState()
    val route = navEntry?.destination?.route.orEmpty()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.message) {
        // Mensagens do ViewModel são exibidas como snackbar e depois limpas.
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.isAuthenticated) {
        if (!state.checkingSession) {
            navController.navigate(if (state.isAuthenticated) "dashboard" else "login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    if (state.checkingSession) {
        LoadingScreen()
        return
    }

    val currentResource = navEntry?.arguments?.getString("resource")
    val dashboardResources = resourceNames.filter { it != "usuarios" || state.user?.cargo == "admin" }
    val title = when {
        route == "dashboard" -> "Visão geral"
        route == "settings" -> "Configurações"
        currentResource != null -> resourceSpecs[currentResource]?.title ?: "Concessionária"
        else -> "Concessionária"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (route != "login") {
                TopAppBar(
                    title = {
                        Column {
                            Text("AUTOMOTIVO", style = MaterialTheme.typography.labelSmall)
                            Text(title, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                navController.navigate("dashboard") {
                                    popUpTo("dashboard") { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Início")
                        }
                        TextButton(
                            onClick = { navController.navigate("settings") },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Ajustes")
                        }
                        if (state.isAuthenticated) {
                            TextButton(
                                onClick = { viewModel.logout() },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) { Text("Sair") }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        },
        bottomBar = {
            if (state.isAuthenticated && (route == "dashboard" || route.startsWith("module/"))) {
                NavigationBar {
                    dashboardResources.forEach { resource ->
                        val spec = resourceSpecs.getValue(resource)
                        NavigationBarItem(
                            selected = currentResource == resource,
                            onClick = {
                                navController.navigate("module/$resource") {
                                    popUpTo("dashboard") { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Text(
                                    resourceEmoji.getValue(resource),
                                    modifier = Modifier.semantics {
                                        contentDescription = spec.title
                                    },
                                    fontSize = 24.sp
                                )
                            },
                            label = { Text(spec.title) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (
                route.startsWith("module/") &&
                currentResource != null &&
                (currentResource != "usuarios" || state.user?.cargo == "admin")
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        navController.currentBackStackEntry?.savedStateHandle?.set("new_record", true)
                    },
                    text = {
                        Text(if (currentResource == "vendas") "Registrar venda" else "Adicionar")
                    },
                    icon = { Text("+") }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (state.isAuthenticated) "dashboard" else "login",
            modifier = Modifier.padding(padding)
        ) {
            composable("login") {
                LoginScreen(state.loading, onLogin = viewModel::login)
            }
            composable("dashboard") {
                DashboardScreen(
                    state = state,
                    settings = settings,
                    onRefresh = viewModel::refreshDashboard
                )
            }
            composable(
                route = "module/{resource}",
                arguments = listOf(navArgument("resource") { type = NavType.StringType })
            ) { entry ->
                val resource = entry.arguments?.getString("resource").orEmpty()
                val openNew by entry.savedStateHandle.getStateFlow("new_record", false)
                    .collectAsState()
                LaunchedEffect(resource) {
                    viewModel.loadResource(resource)
                    val lookups = when (resource) {
                        "veiculos" -> listOf("marcas")
                        "vendas" -> if (state.user?.cargo == "admin") {
                            listOf("clientes", "veiculos", "usuarios")
                        } else listOf("clientes", "veiculos")
                        else -> emptyList()
                    }
                    if (lookups.isNotEmpty()) viewModel.loadLookups(lookups)
                }
                ModuleScreen(
                    resource = resource,
                    state = state,
                    vehicleSort = settings.vehicleSort,
                    isAdmin = state.user?.cargo == "admin",
                    openNew = openNew,
                    onNewConsumed = { entry.savedStateHandle["new_record"] = false },
                    onRefresh = { viewModel.loadResource(resource) },
                    onSave = { id, record -> viewModel.save(resource, id, record) },
                    onDelete = { id -> viewModel.delete(resource, id) }
                )
            }
            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    onUpdate = { displayName, dark, notifications, sort ->
                        scope.launch {
                            preferences.updateSettings(displayName, dark, notifications, sort)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(14.dp))
                Text("Preparando sua concessionária", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun LoginScreen(loading: Boolean, onLogin: (String, String) -> Unit) {
    // Os estados locais armazenam os campos enquanto o usuário ainda não enviou o login.
    var identity by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(Modifier.padding(24.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🚘", fontSize = 34.sp)
                        Text(
                            "GESTÃO AUTOMOTIVA",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Tudo em movimento.", style = MaterialTheme.typography.headlineSmall)
                        Text("Estoque, clientes e vendas em um só lugar.")
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("Bem-vindo de volta", style = MaterialTheme.typography.headlineSmall)
                Text("Entre para acessar sua concessionária.")
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(
                    value = identity,
                    onValueChange = { identity = it },
                    label = { Text("Usuário ou email") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Senha") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Ocultar" else "Mostrar")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { onLogin(identity, password) },
                    enabled = !loading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    if (loading) CircularProgressIndicator(modifier = Modifier.height(20.dp))
                    else Text("Entrar na minha conta", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    state: AppUiState,
    settings: AppSettings,
    onRefresh: () -> Unit
) {
    // Atualiza os indicadores assim que o painel entra em composição.
    LaunchedEffect(Unit) { onRefresh() }
    val dashboard = state.dashboard
    val greeting = settings.displayName.ifBlank { state.user?.nome.orEmpty() }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PAINEL DA CONCESSIONÁRIA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primaryContainer)
                    Text(
                        "Olá, ${greeting.ifBlank { "por aqui" }}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "Acompanhe o desempenho e o estoque da sua loja.",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                    )
                }
            }
        }
        item {
            Text("Resumo do negócio", style = MaterialTheme.typography.titleLarge)
        }
        if (state.loading && dashboard == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Veículos", (dashboard?.total_veiculos ?: 0).toString(), "🚘", Modifier.weight(1f))
                    StatCard("Disponíveis", (dashboard?.veiculos_disponiveis ?: 0).toString(), "✓", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Vendidos", (dashboard?.veiculos_vendidos ?: 0).toString(), "↗", Modifier.weight(1f))
                    StatCard("Clientes", (dashboard?.total_clientes ?: 0).toString(), "👥", Modifier.weight(1f))
                }
            }
            item {
                StatCard(
                    "Vendas realizadas",
                    (dashboard?.total_vendas ?: 0).toString(),
                    "🧾",
                    Modifier.fillMaxWidth(),
                    iconOnRight = true
                )
            }
            item {
                StatCard(
                    "Ganhos totais",
                    (dashboard?.total_ganhos ?: 0.0).asCurrencyAmount(),
                    "R$",
                    Modifier.fillMaxWidth(),
                    iconBeforeValue = true
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: String,
    modifier: Modifier = Modifier,
    iconOnRight: Boolean = false,
    iconBeforeValue: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (iconBeforeValue) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(icon, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.tertiary)
                    Text(
                        " $value",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else if (iconOnRight) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        value,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(icon, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
                }
            } else {
                Text(icon, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
                Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ModuleScreen(
    resource: String,
    state: AppUiState,
    vehicleSort: String,
    isAdmin: Boolean,
    openNew: Boolean,
    onNewConsumed: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (Long?, Record) -> Unit,
    onDelete: (Long) -> Unit
) {
    // Mantém temporariamente o registro sendo criado/editado ou excluído.
    val spec = resourceSpecs[resource]
    var editing by remember { mutableStateOf<Record?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Record?>(null) }

    LaunchedEffect(openNew) {
        if (openNew) {
            editing = null
            showForm = true
            onNewConsumed()
        }
    }
    if (spec == null) {
        Text("Módulo não encontrado.", modifier = Modifier.padding(24.dp))
        return
    }
    if (resource == "usuarios" && !isAdmin) {
        Text("Apenas administradores podem gerenciar funcionários.", modifier = Modifier.padding(24.dp))
        return
    }
    if (showForm) {
        RecordEditor(
            resource = resource,
            spec = spec,
            record = editing,
            lookups = state.lookups,
            isAdmin = isAdmin,
            onDismiss = { showForm = false },
            onSave = { record ->
                onSave(editing?.id, record)
                showForm = false
            }
        )
    }
    deleting?.let { record ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Excluir registro?") },
            text = { Text("Esta ação não pode ser desfeita. Se houver dados relacionados, a API recusará a exclusão.") },
            confirmButton = {
                Button(onClick = {
                    record.id?.let(onDelete)
                    deleting = null
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        Text(
            when (resource) {
                "veiculos" -> "Gerencie seu estoque de veículos."
                "clientes" -> "Mantenha os dados dos seus clientes organizados."
                "marcas" -> "Consulte e organize as marcas do estoque."
                "vendas" -> "Acompanhe as vendas registradas pela equipe."
                "usuarios" -> "Gerencie os acessos da sua equipe."
                else -> ""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    "${state.records.size} registro(s)",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(14.dp)) {
                Text("↻  Atualizar")
            }
        }
        if (state.loading && state.records.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.records.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(resourceEmoji[resource].orEmpty(), fontSize = 34.sp)
                    Text("Ainda não há registros", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (resource == "vendas") {
                            "Toque em Registrar venda para associar um cliente aos veículos."
                        } else {
                            "Toque em Adicionar para criar o primeiro registro."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(
                if (resource == "veiculos" && vehicleSort == "preco") {
                    state.records.sortedBy { it.preco }
                } else state.records,
                key = { it.id ?: it.hashCode().toLong() }
            ) { record ->
                RecordCard(
                    resource = resource,
                    record = record,
                    canEdit = !spec.createOnly,
                    canDelete = !spec.createOnly,
                    onEdit = { editing = record; showForm = true },
                    onDelete = { deleting = record }
                )
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun RecordCard(
    resource: String,
    record: Record,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (resource == "veiculos" && !record.imagem_url.isNullOrBlank()) {
                AsyncImage(
                    model = record.imagem_url,
                    contentDescription = record.titleFor(resource),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
            Text(record.titleFor(resource), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                record.subtitleFor(resource),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            when (resource) {
                "veiculos" -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if ((record.quantidade_estoque ?: 1) == 0) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            if ((record.quantidade_estoque ?: 1) == 0) "Sem estoque"
                            else "Disponível: ${record.quantidade_estoque ?: 1}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text(
                        record.preco?.asCurrency() ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                "vendas" -> Text(
                    "${record.data_venda ?: "—"} · ${record.valor_venda?.asCurrency() ?: "—"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                "clientes" -> Text(
                    record.telefone.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (canEdit || canDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (canEdit) TextButton(onClick = onEdit) { Text("Editar") }
                    if (canDelete) TextButton(onClick = onDelete) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordEditor(
    resource: String,
    spec: ResourceSpec,
    record: Record?,
    lookups: Map<String, List<Record>>,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSave: (Record) -> Unit
) {
    // Vendas usam um fluxo próprio, pois envolvem cliente, vários veículos e estoque.
    if (resource == "vendas") {
        SaleEditor(
            lookups = lookups,
            onDismiss = onDismiss,
            onSave = onSave
        )
        return
    }
    val values = remember(record?.id) {
        mutableStateMapOf<String, String>().apply {
            spec.fields.forEach { field -> put(field.key, record?.fieldValue(field.key).orEmpty()) }
            if (resource == "veiculos") {
                put("marca_nome", record?.marca_nome.orEmpty())
                put("quantidade_estoque", record?.quantidade_estoque?.toString() ?: "1")
            }
        }
    }
    val fields = if (resource == "usuarios") {
        spec.fields.map { if (it.key == "senha") it.copy(required = record == null) else it }
    } else spec.fields
    val visibleFields = fields.filter { it.key != "usuario_id" || isAdmin }
    val context = LocalContext.current
    var showValidationErrors by remember(record?.id) { mutableStateOf(false) }
    val missing = visibleFields.any { field ->
        val required = field.required
        val value = if (resource == "veiculos" && field.key == "marca_id") {
            values["marca_nome"].orEmpty()
        } else values[field.key].orEmpty()
        fieldValidationError(field.key, value, required) != null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (record == null) "Novo ${spec.title.lowercase().removeSuffix("s")}" else "Editar registro") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleFields.forEach { field ->
                    val choices = choicesFor(field.key, lookups)
                    if (resource == "veiculos" && field.key == "marca_id") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BrandField(
                                value = values["marca_nome"].orEmpty(),
                                choices = choices,
                                onValueChange = { name, id ->
                                    values["marca_nome"] = name
                                    values["marca_id"] = id.orEmpty()
                                }
                            )
                            if (showValidationErrors) {
                                fieldValidationError(
                                    "marca_id",
                                    values["marca_nome"].orEmpty(),
                                    field.required
                                )?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    } else if (choices.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ChoiceField(
                                label = field.label,
                                value = values[field.key].orEmpty(),
                                choices = choices,
                                onSelect = { values[field.key] = it.toString() }
                            )
                            if (showValidationErrors) {
                                fieldValidationError(field.key, values[field.key].orEmpty(), field.required)
                                    ?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    } else if (field.key == "data_venda") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val calendar = Calendar.getInstance()
                                    values[field.key]?.let { value ->
                                        runCatching {
                                            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                                isLenient = false
                                            }.parse(value)
                                        }.getOrNull()?.let(calendar::setTime)
                                    }
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, day ->
                                            values[field.key] = String.format(
                                                Locale.US,
                                                "%04d-%02d-%02d",
                                                year,
                                                month + 1,
                                                day
                                            )
                                        },
                                        calendar.get(Calendar.YEAR),
                                        calendar.get(Calendar.MONTH),
                                        calendar.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val formattedDate = runCatching {
                                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                        isLenient = false
                                    }.parse(values[field.key].orEmpty())?.let {
                                        SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(it)
                                    }
                                }.getOrNull()
                                Text("${field.label}: ${formattedDate ?: "Selecionar data"}")
                            }
                            if (showValidationErrors) {
                                fieldValidationError(field.key, values[field.key].orEmpty(), field.required)
                                    ?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    } else {
                        val fieldError = if (showValidationErrors) {
                            fieldValidationError(field.key, values[field.key].orEmpty(), field.required)
                        } else null
                        OutlinedTextField(
                            value = values[field.key].orEmpty(),
                            onValueChange = {
                                values[field.key] = when (field.key) {
                                    "preco", "valor_venda" -> normalizeCurrencyInput(it)
                                    "ano", "quilometragem", "cpf" -> it.filter(Char::isDigit)
                                        .let { digits -> if (field.key == "cpf") digits.take(11) else digits }
                                    "quantidade_estoque" -> it.filter(Char::isDigit)
                                    else -> it
                                }
                            },
                            label = { Text(field.label) },
                            singleLine = field.key != "endereco" && field.key != "descricao",
                            isError = fieldError != null,
                            supportingText = fieldError?.let { error -> ({ Text(error) }) },
                            visualTransformation = if (field.key == "senha") PasswordVisualTransformation()
                            else VisualTransformation.None,
                            keyboardOptions = when (field.key) {
                                "preco", "valor_venda" -> KeyboardOptions.Default.copy(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                                )
                                "ano", "quilometragem", "cpf", "quantidade_estoque" -> KeyboardOptions.Default.copy(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                )
                                "telefone" -> KeyboardOptions.Default.copy(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                                )
                                "email" -> KeyboardOptions.Default.copy(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
                                )
                                else -> KeyboardOptions.Default
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (resource == "vendas") {
                    Text("Após confirmar, o veículo sai do estoque disponível e fica vinculado a esta venda.")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showValidationErrors = true
                    if (!missing) onSave(values.toRecord(resource))
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun SaleEditor(
    lookups: Map<String, List<Record>>,
    onDismiss: () -> Unit,
    onSave: (Record) -> Unit
) {
    // Filtra somente veículos com unidades disponíveis antes da montagem do formulário.
    val clients = lookups["clientes"].orEmpty()
    val availableVehicles = lookups["veiculos"].orEmpty()
        .filter {
            (it.quantidade_estoque ?: if (it.status == "disponivel") 1 else 0) > 0
        }
    var selectedClient by remember { mutableStateOf("") }
    val selectedVehicles = remember { mutableStateMapOf<Long, Int>() }
    var saleDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date()))
    }
    var paymentMethod by remember { mutableStateOf("") }
    val context = LocalContext.current
    val selectedItems = selectedVehicles.filterValues { it > 0 }
    val total = availableVehicles
        .filter { it.id in selectedItems.keys }
        .sumOf { vehicle ->
            (vehicle.preco ?: 0.0) * (vehicle.id?.let(selectedItems::get) ?: 0)
        }
    val totalQuantity = selectedItems.values.sum()
    val canSave = selectedClient.toLongOrNull() != null &&
        selectedItems.isNotEmpty() &&
        paymentMethod.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar venda") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("1. Escolha o cliente", style = MaterialTheme.typography.titleMedium)
                if (clients.isEmpty()) {
                    Text("Cadastre um cliente antes de registrar a venda.")
                }
                ChoiceField(
                    label = "Cliente",
                    value = selectedClient,
                    choices = clients.mapNotNull { client ->
                        client.id?.let { Choice(it.toString(), client.nome.orEmpty()) }
                    },
                    onSelect = { selectedClient = it }
                )

                Text("2. Selecione os veículos", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$totalQuantity carro(s) selecionado(s) de ${availableVehicles.sumOf {
                        it.quantidade_estoque ?: 1
                    }} disponível(is).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (availableVehicles.isEmpty()) {
                    Text("Não há veículos disponíveis para venda.")
                } else {
                    availableVehicles.forEach { vehicle ->
                        val id = vehicle.id ?: return@forEach
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selectedVehicles[id] != null,
                                    onCheckedChange = {
                                        if (it) selectedVehicles[id] = 1 else selectedVehicles.remove(id)
                                    }
                                )
                                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                    Text(
                                        listOfNotNull(vehicle.marca_nome, vehicle.modelo, vehicle.ano?.toString())
                                            .joinToString(" "),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        vehicle.preco?.asCurrency() ?: "Preço não informado",
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (selectedVehicles[id] != null) {
                                    val stock = vehicle.quantidade_estoque ?: 1
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = {
                                                val quantity = (selectedVehicles[id] ?: 1) - 1
                                                if (quantity == 0) selectedVehicles.remove(id)
                                                else selectedVehicles[id] = quantity
                                            },
                                            enabled = (selectedVehicles[id] ?: 1) > 1
                                        ) { Text("−") }
                                        Text(
                                            "${selectedVehicles[id]}",
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                selectedVehicles[id] = (selectedVehicles[id] ?: 0) + 1
                                            },
                                            enabled = (selectedVehicles[id] ?: 0) < stock
                                        ) { Text("+") }
                                    }
                                }
                            }
                        }
                    }
                }

                Text("3. Dados da venda", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = {
                        val calendar = Calendar.getInstance()
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                saleDate = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    year,
                                    month + 1,
                                    day
                                )
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val formattedDate = runCatching {
                        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(saleDate)?.let {
                            SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(it)
                        }
                    }.getOrNull()
                    Text("Data da venda: ${formattedDate ?: saleDate}")
                }
                ChoiceField(
                    label = "Forma de pagamento",
                    value = paymentMethod,
                    choices = listOf(
                        Choice("dinheiro", "Dinheiro"),
                        Choice("pix", "Pix"),
                        Choice("debito", "Débito"),
                        Choice("credito", "Crédito")
                    ),
                    onSelect = { paymentMethod = it }
                )
                Text(
                    "Total: ${total.asCurrency()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Record(
                            cliente_id = selectedClient.toLongOrNull(),
                            itens = selectedItems.map { (id, quantity) ->
                                SaleItem(veiculo_id = id, quantidade = quantity)
                            },
                            data_venda = saleDate,
                            forma_pagamento = paymentMethod.trim()
                        )
                    )
                },
                enabled = canSave
            ) { Text("Confirmar venda") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ChoiceField(
    label: String,
    value: String,
    choices: List<Choice>,
    onSelect: (String) -> Unit
) {
    // Campo reutilizável que apresenta uma seleção em menu suspenso.
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = choices.firstOrNull { it.value == value }?.label.orEmpty()
    Column {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (selectedLabel.isBlank()) "Selecionar $label" else "$label: $selectedLabel")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label) },
                    onClick = { onSelect(choice.value); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun BrandField(
    value: String,
    choices: List<Choice>,
    onValueChange: (String, String?) -> Unit
) {
    // Permite escolher uma marca existente ou digitar uma nova marca para o veículo.
    var expanded by remember { mutableStateOf(false) }
    val matchingChoices = choices.filter {
        value.isBlank() || it.label.contains(value.trim(), ignoreCase = true)
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { typed ->
                val match = choices.firstOrNull { it.label.equals(typed.trim(), ignoreCase = true) }
                onValueChange(typed, match?.value)
                expanded = true
            },
            label = { Text("Marca") },
            singleLine = true,
            trailingIcon = {
                TextButton(onClick = { expanded = !expanded }) { Text("▼") }
            },
            modifier = Modifier.fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded && matchingChoices.isNotEmpty(),
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            matchingChoices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label) },
                    onClick = {
                        onValueChange(choice.label, choice.value)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun choicesFor(field: String, lookups: Map<String, List<Record>>): List<Choice> {
    if (field == "cargo") return listOf(Choice("admin", "Administrador"), Choice("vendedor", "Vendedor"))
    val resource = when (field) {
        "marca_id" -> "marcas"
        "cliente_id" -> "clientes"
        "veiculo_id" -> "veiculos"
        "usuario_id" -> "usuarios"
        else -> return emptyList()
    }
    return lookups[resource].orEmpty()
        .filter { field != "veiculo_id" || it.status == "disponivel" }
        .mapNotNull { item ->
            val id = item.id ?: return@mapNotNull null
            val label = when (resource) {
                "marcas" -> item.nome
                "clientes", "usuarios" -> item.nome
                "veiculos" -> listOfNotNull(item.marca_nome, item.modelo, item.ano?.toString()).joinToString(" ")
                else -> null
            }.orEmpty()
            Choice(id.toString(), label)
        }
}

private fun Record.fieldValue(key: String): String? = when (key) {
    "nome" -> nome
    "usuario" -> usuario
    "email" -> email
    "cargo" -> cargo
    "cpf" -> cpf
    "telefone" -> telefone
    "endereco" -> endereco
    "pais_origem" -> pais_origem
    "marca_id" -> marca_id?.toString()
    "modelo" -> modelo
    "ano" -> ano?.toString()
    "cor" -> cor
    "quilometragem" -> quilometragem?.toString()
    "preco" -> preco?.let(::formatCurrencyForInput)
    "quantidade_estoque" -> quantidade_estoque?.toString()
    "descricao" -> descricao
    "imagem_url" -> imagem_url
    "cliente_id" -> cliente_id?.toString()
    "veiculo_id" -> veiculo_id?.toString()
    "usuario_id" -> usuario_id?.toString()
    "data_venda" -> java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
    "valor_venda" -> valor_venda?.let(::formatCurrencyForInput)
    "forma_pagamento" -> forma_pagamento
    else -> null
}

private fun Map<String, String>.toRecord(resource: String): Record {
    fun text(key: String): String? = get(key)?.trim()?.takeIf(String::isNotEmpty)
    fun long(key: String): Long? = text(key)?.toLongOrNull()
    fun int(key: String): Int? = text(key)?.toIntOrNull()
    fun decimal(key: String): Double? = parseCurrency(text(key))
    return when (resource) {
        "usuarios" -> Record(
            nome = text("nome"), email = text("email"),
            cargo = text("cargo"), senha = text("senha")
        )
        "clientes" -> Record(
            nome = text("nome"), cpf = text("cpf"), telefone = text("telefone"),
            email = text("email"), endereco = text("endereco")
        )
        "marcas" -> Record(nome = text("nome"), pais_origem = text("pais_origem"))
        "veiculos" -> Record(
            marca_id = long("marca_id"), modelo = text("modelo"), ano = int("ano"),
            cor = text("cor"), quilometragem = int("quilometragem"), preco = decimal("preco"),
            quantidade_estoque = int("quantidade_estoque"),
            descricao = text("descricao"), imagem_url = text("imagem_url"),
            marca_nome = text("marca_nome")
        )
        "vendas" -> Record(
            cliente_id = long("cliente_id"), veiculo_id = long("veiculo_id"),
            usuario_id = long("usuario_id"), data_venda = text("data_venda"),
            valor_venda = decimal("valor_venda"), forma_pagamento = text("forma_pagamento")
        )
        else -> Record()
    }
}

private fun fieldValidationError(key: String, value: String, required: Boolean): String? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return if (required) "Campo obrigatório." else null
    return when (key) {
        "marca_id" -> null
        "ano" -> if (trimmed.toIntOrNull()?.let { it > 0 } == true) null else "Informe um ano válido."
        "quilometragem" -> if (trimmed.toIntOrNull()?.let { it >= 0 } == true) null
            else "Informe uma quilometragem válida."
        "quantidade_estoque" -> if (trimmed.toIntOrNull()?.let { it >= 0 } == true) null
            else "Informe uma quantidade válida."
        "cpf" -> if (trimmed.length == 11) null else "O CPF deve conter 11 números."
        "preco", "valor_venda" -> if (parseCurrency(trimmed)?.let { it >= 0 } == true) null
            else "Informe um valor válido."
        "cliente_id", "veiculo_id", "usuario_id" ->
            if (trimmed.toLongOrNull()?.let { it > 0 } == true) null else "Selecione uma opção válida."
        else -> null
    }
}

internal fun normalizeCurrencyInput(input: String): String {
    val value = input.replace("R$", "", ignoreCase = true).filterNot(Char::isWhitespace)
    if (value.isBlank()) return ""

    val commaIndex = value.lastIndexOf(',')
    val dotIndex = value.lastIndexOf('.')
    val separatorIndex = maxOf(commaIndex, dotIndex)
    if (separatorIndex >= 0) {
        val groups = value.split(',', '.')
        val isThousandsGrouping = groups.size > 1 &&
            groups.first().length in 1..3 && groups.first().all(Char::isDigit) &&
            groups.drop(1).all { it.length == 3 && it.all(Char::isDigit) }
        val isDecimalSeparator = commaIndex >= 0 && dotIndex >= 0 ||
            value.length - separatorIndex - 1 in 1..2
        if (isThousandsGrouping && !isDecimalSeparator) return value.filter(Char::isDigit)

        val integer = value.substring(0, separatorIndex).filter(Char::isDigit)
        val fraction = value.substring(separatorIndex + 1).filter(Char::isDigit).take(2)
        return if (fraction.isNotEmpty() || value.endsWith(',') || value.endsWith('.')) {
            "$integer,$fraction"
        } else integer
    }

    return value.filter(Char::isDigit)
}

private fun formatCurrencyForInput(value: Double): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(value)

internal fun parseCurrency(value: String?): Double? {
    val normalized = value?.trim()?.takeIf(String::isNotEmpty)?.let(::normalizeCurrencyInput)
        ?.replace(",", ".")
    return normalized?.toDoubleOrNull()
}

private fun Record.titleFor(resource: String): String = when (resource) {
    "usuarios" -> nome.orEmpty()
    "clientes" -> nome.orEmpty()
    "marcas" -> nome.orEmpty()
    "veiculos" -> listOfNotNull(marca_nome, modelo, ano?.toString()).joinToString(" ")
    "vendas" -> "${cliente_nome ?: "Cliente"} · ${marca_nome.orEmpty()} ${veiculo_modelo.orEmpty()}"
    else -> nome.orEmpty()
}

private fun Record.subtitleFor(resource: String): String = when (resource) {
    "usuarios" -> "${cargo.orEmpty()} · ${email.orEmpty()}"
    "clientes" -> "${cpf.orEmpty()} · ${email.orEmpty()}"
    "marcas" -> pais_origem.orEmpty()
    "veiculos" -> "${cor.orEmpty()} · ${quilometragem ?: 0} km"
    "vendas" -> "${quantidade ?: 1} unidade(s) · Vendedor: ${vendedor_nome.orEmpty()} · ${forma_pagamento.orEmpty()}"
    else -> ""
}

private fun Double.asCurrency(): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(this)

private fun Double.asCurrencyAmount(): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(this)

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    onUpdate: (String?, Boolean?, Boolean?, String?) -> Unit
) {
    // Preferências da interface são atualizadas por callbacks persistidos no DataStore.
    var displayName by remember(settings.displayName) { mutableStateOf(settings.displayName) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Personalize sua experiência", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Essas preferências são salvas neste dispositivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Perfil", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nome de exibição") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdate(displayName.trim(), null, null, null) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Salvar nome")
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PreferenceSwitch("Tema escuro", settings.darkTheme) {
                    onUpdate(null, it, null, null)
                }
                PreferenceSwitch("Preferir notificações", settings.notifications) {
                    onUpdate(null, null, it, null)
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Ordenação dos veículos", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onUpdate(null, null, null, "recentes") },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (settings.vehicleSort == "recentes") "✓ Recentes" else "Recentes")
                    }
                    OutlinedButton(
                        onClick = { onUpdate(null, null, null, "preco") },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (settings.vehicleSort == "preco") "✓ Menor preço" else "Menor preço")
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
